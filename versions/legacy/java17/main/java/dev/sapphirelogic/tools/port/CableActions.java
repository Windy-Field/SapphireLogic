package dev.sapphirelogic.tools.port;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 两种粉末只在命中插口时接线，其他点击继续交给原版和设备处理 */
public final class CableActions implements UseBlockCallback, UseItemCallback, ServerTickEvents.EndWorldTick,
        ServerChunkEvents.Load, ServerChunkEvents.Unload {
    private static final int RADIUS = 5;
    private static final int MAX_REACH_SQUARED = 36;
    private final Map<ServerPlayer, Session> sessions = new WeakHashMap<>();

    /** 复用原版右键数据包，服务端依据真实物品和命中点复核操作 */
    public static void initialize() {

        CableActions actions = new CableActions();
        UseBlockCallback.EVENT.register(actions);
        UseItemCallback.EVENT.register(actions);
        ServerTickEvents.END_WORLD_TICK.register(actions);
        ServerChunkEvents.CHUNK_LOAD.register(actions);
        ServerChunkEvents.CHUNK_UNLOAD.register(actions);
    }

    /** 点击端子时先处理换材料，其他器件仍只响应插口上的点击 */
    @Override
    public InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean wiring = CableMaterial.held(held) != CableMaterial.NONE;
        boolean cutting = held.is(Items.SHEARS);
        boolean switching = player.isShiftKeyDown() && (held.isEmpty() || wiring);
        if (!wiring && !cutting && !switching) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        switching = switching && state.getBlock() instanceof SwitchableSocket;
        Socket pin = Socket.hit(state, hit, cutting);
        if (!switching && pin == null) {
            if (cutting) {
                return cutLine(player);
            }
            return InteractionResult.PASS;
        }
        if (!switching && wiring && player.isShiftKeyDown()) {
            return cancel(player);
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer && level instanceof ServerLevel) {
            ServerPlayer user = (ServerPlayer) player;
            ServerLevel server = (ServerLevel) level;
            if (user.distanceToSqr(Vec3.atCenterOf(pos)) > MAX_REACH_SQUARED) {
                return InteractionResult.FAIL;
            }
            if (switching) {
                SwitchableSocket device = (SwitchableSocket) state.getBlock();
                sessionFor(user).clear();
                device.switchMaterial(server, pos, state, user);
            } else {
                Endpoint point = new Endpoint(pos, state, pin.name);
                handle(server, user, held, point, pin);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** 悬空线后方可能没有方块，右键空气也要检查准星 */
    @Override
    public InteractionResultHolder<ItemStack> interact(Player player, Level level, InteractionHand hand) {
        InteractionResult result = useInAir(player, hand);
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    /** 旧版使用物品时同时返回操作结果与剩余物品 */
    private InteractionResult useInAir(Player player, InteractionHand hand) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.SHEARS)) {
            return cutLine(player);
        }
        if (player.isShiftKeyDown() && CableMaterial.held(held) != CableMaterial.NONE) {
            return cancel(player);
        }
        return InteractionResult.PASS;
    }

    /** 客户端由悬停高亮处理，服务端独立检查距离、遮挡和操作权限 */
    private InteractionResult cutLine(Player player) {
        if (!(player instanceof ServerPlayer)) {
            return InteractionResult.PASS;
        }
        ServerPlayer user = (ServerPlayer) player;
        ServerLevel level = (ServerLevel) user.level();
        CableBook book = CableBook.get(level);
        CablePick hit = CablePick.find(player, book);
        Cable cable = hit.cable();
        if (cable == null) {
            return InteractionResult.PASS;
        }
        if (!user.mayBuild() || !level.mayInteract(user, hit.position())
                || !level.mayInteract(user, cable.source.pos) || !level.mayInteract(user, cable.target.pos)) {
            return InteractionResult.FAIL;
        }
        book.cutLine(level, hit);
        book.flush(level);
        sessionFor(user).clear();
        feedback(user, "cut");
        return InteractionResult.SUCCESS;
    }

    /** 处理完变动再同步附近的连接，站在原地时不重复发包 */
    @Override
    public void onEndTick(ServerLevel level) {
        CableBook book = CableBook.get(level);
        book.flush(level);
        for (ServerPlayer player : level.players()) {
            Session session = sessionFor(player);
            if (session.start != null) {
                Socket first = session.start.resolve(level);
                if (first == null || !session.hasMaterial(player, first)) {
                    session.clear();
                }
            }
            session.sync(player, book);
        }
    }

    /** 区块恢复时重新检查跨区块连接 */
    @Override
    public void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        CableBook.get(level).refresh(chunk.getPos());
    }

    /** 区块卸载后让远端设备重新取值 */
    @Override
    public void onChunkUnload(ServerLevel level, LevelChunk chunk) {
        CableBook.get(level).refresh(chunk.getPos());
    }

    /** 第一次点击记录起点，第二次校验方向和位宽，成功后才扣一份粉末 */
    private void handle(ServerLevel level, ServerPlayer player, ItemStack held, Endpoint point, Socket pin) {
        Session session = sessionFor(player);
        CableBook book = CableBook.get(level);
        if (held.is(Items.SHEARS)) {
            session.start = null;
            if (book.cut(level, point)) {
                feedback(player, "cut");
            } else {
                feedback(player, "empty");
            }
        } else if (CableMaterial.held(held) != CableMaterial.required(pin)) {
            feedback(player, CableMaterial.required(pin).hint);
        } else if (session.start == null) {
            if (pin.input && book.occupied(point)) {
                feedback(player, "occupied");
            } else {
                session.start = point;
                feedback(player, "start");
            }
        } else {
            finish(level, player, session, held, point, pin);
        }
        book.flush(level);
        session.revision = -1;
        session.sync(player, book);
    }

    /** 不论先点哪端，存档总是从输出指向输入 */
    private void finish(ServerLevel level, ServerPlayer player, Session session, ItemStack held,
                        Endpoint point, Socket pin) {
        Endpoint first = session.start;
        Socket start = first.resolve(level);
        String error = Cable.error(first, start, point, pin);
        if (start == null || !level.mayInteract(player, first.pos)) {
            session.start = null;
            feedback(player, "missing");
            return;
        }
        if (error != null) {
            feedback(player, error);
            return;
        }
        Endpoint source = first;
        Endpoint target = point;
        if (start.input) {
            source = point;
            target = first;
        }
        CableBook book = CableBook.get(level);
        if (book.occupied(target)) {
            feedback(player, "occupied");
            return;
        }
        CableMaterial payment = CableMaterial.NONE;
        if (!player.getAbilities().instabuild) {
            payment = CableMaterial.required(pin);
        }
        Cable cable = new Cable(source, target, payment);
        String problem = CablePath.check(level, cable);
        if (problem != null) {
            feedback(player, problem);
            return;
        }
        book.connect(cable);
        if (payment != CableMaterial.NONE) {
            held.shrink(1);
        }
        session.start = null;
        feedback(player, "connected");
    }

    /** 只取消自己的未完成操作 */
    private InteractionResult cancel(Player player) {
        if (player instanceof ServerPlayer) {
            ServerPlayer user = (ServerPlayer) player;
            sessionFor(user).clear();
            feedback(user, "cancel");
        }
        return InteractionResult.SUCCESS;
    }

    /** 切换维度后不沿用上一个世界的起点 */
    private Session sessionFor(ServerPlayer player) {
        Session session = sessions.get(player);
        if (session == null || session.level != (ServerLevel) player.level()) {
            session = new Session((ServerLevel) player.level());
            sessions.put(player, session);
        }
        return session;
    }

    /** 使用原版操作栏文字，不向聊天记录刷屏 */
    private void feedback(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("sapphirelogic.port." + key), true);
    }

    /** 玩家自己的接线起点和最后一次收到的可见范围 */
    private static final class Session {
        private final ServerLevel level;
        private long revision = -1;
        private ChunkPos center;
        private Endpoint start;

        /** 将接线限定在玩家所在维度 */
        private Session(ServerLevel level) {
            this.level = level;
        }

        /** 手上换成另一种材料时结束原来的接线 */
        private boolean hasMaterial(ServerPlayer player, Socket first) {
            CableMaterial material = CableMaterial.required(first);
            return CableMaterial.held(player.getMainHandItem()) == material
                    || CableMaterial.held(player.getOffhandItem()) == material;
        }

        /** 清除起点并让客户端在下一次同步时撤掉预览 */
        private void clear() {
            start = null;
            revision = -1;
        }

        /** 玩家跨区块或拓扑变化时分批发送周围的线缆 */
        private void sync(ServerPlayer player, CableBook book) {
            ChunkPos chunk = player.chunkPosition();
            if (chunk.equals(center) && revision == book.revision()) {
                return;
            }
            if (!ServerPlayNetworking.canSend(player, CablePacket.TYPE)) {
                return;
            }
            center = chunk;
            revision = book.revision();
            List<Cable> list = new ArrayList<>(book.nearby(chunk, RADIUS));
            int offset = 0;
            do {
                int end = Math.min(offset + CablePacket.PER_PACKET, list.size());
                CablePacket packet = new CablePacket(offset == 0, list.subList(offset, end), start);
                ServerPlayNetworking.send(player, CablePacket.TYPE, packet.encode());
                offset = end;
            } while (offset < list.size());
        }
    }
}
