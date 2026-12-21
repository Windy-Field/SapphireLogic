package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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

/** 蓝晶粉只在命中插口时接线，其他点击继续交给原版和设备处理 */
public final class CableActions implements UseBlockCallback, UseItemCallback, ServerTickEvents.EndLevelTick,
        ServerChunkEvents.Load, ServerChunkEvents.Unload {
    private static final int RADIUS = 5;
    private static final Identifier DUST = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, "sapphire_dust");
    private final Map<ServerPlayer, Session> sessions = new WeakHashMap<>();

    /** 复用原版右键数据包，服务端依据真实物品和命中点复核操作 */
    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(CablePacket.TYPE, new CablePacket.Format());
        CableActions actions = new CableActions();
        UseBlockCallback.EVENT.register(actions);
        UseItemCallback.EVENT.register(actions);
        ServerTickEvents.END_LEVEL_TICK.register(actions);
        ServerChunkEvents.CHUNK_LOAD.register(actions);
        ServerChunkEvents.CHUNK_UNLOAD.register(actions);
    }

    /** 取出已注册的蓝晶粉，客户端悬停和服务端扣料共用 */
    public static Item dust() {
        return BuiltInRegistries.ITEM.getValue(DUST);
    }

    /** 准星偏离触点时返回 PASS，工作台、拉杆和换向操作都照常响应 */
    @Override
    public InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean wiring = held.is(dust());
        if (player.isSpectator() || (!wiring && !held.is(Items.SHEARS))) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Socket pin = Socket.hit(state, hit, held.is(Items.SHEARS));
        if (pin == null) {
            return InteractionResult.PASS;
        }
        if (wiring && player.isShiftKeyDown()) {
            return cancel(player);
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer && level instanceof ServerLevel) {
            ServerPlayer user = (ServerPlayer) player;
            ServerLevel server = (ServerLevel) level;
            if (!user.isWithinBlockInteractionRange(pos, 0.5)) {
                return InteractionResult.FAIL;
            }
            Endpoint point = new Endpoint(pos, state, pin.name);
            handle(server, user, held, point, pin);
        }
        return InteractionResult.SUCCESS;
    }

    /** 潜行对空气右键也能取消，不要求找到原来的插口 */
    @Override
    public InteractionResult interact(Player player, Level level, InteractionHand hand) {
        if (player.isShiftKeyDown() && player.getItemInHand(hand).is(dust())) {
            return cancel(player);
        }
        return InteractionResult.PASS;
    }

    /** 处理完变动再同步附近的连接，站在原地时不重复发包 */
    @Override
    public void onEndTick(ServerLevel level) {
        CableBook book = CableBook.get(level);
        book.flush(level);
        for (ServerPlayer player : level.players()) {
            Session session = sessionFor(player);
            if (session.start != null && !player.getMainHandItem().is(dust()) && !player.getOffhandItem().is(dust())) {
                session.start = null;
                session.revision = -1;
            }
            session.sync(player, book);
        }
    }

    /** 区块恢复时重新检查跨区块连接 */
    @Override
    public void onChunkLoad(ServerLevel level, LevelChunk chunk, boolean generated) {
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
        boolean paid = !player.hasInfiniteMaterials();
        book.connect(new Cable(source, target, paid));
        if (paid) {
            held.shrink(1);
        }
        session.start = null;
        feedback(player, "connected");
    }

    /** 只取消自己的未完成操作 */
    private InteractionResult cancel(Player player) {
        if (player instanceof ServerPlayer) {
            ServerPlayer user = (ServerPlayer) player;
            Session session = sessionFor(user);
            session.start = null;
            session.revision = -1;
            feedback(user, "cancel");
        }
        return InteractionResult.SUCCESS;
    }

    /** 切换维度后不沿用上一个世界的起点 */
    private Session sessionFor(ServerPlayer player) {
        Session session = sessions.get(player);
        if (session == null || session.level != player.level()) {
            session = new Session(player.level());
            sessions.put(player, session);
        }
        return session;
    }

    /** 使用原版操作栏文字，不向聊天记录刷屏 */
    private void feedback(ServerPlayer player, String key) {
        player.sendOverlayMessage(Component.translatable("sapphirelogic.port." + key));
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
                ServerPlayNetworking.send(player, packet);
                offset = end;
            } while (offset < list.size());
        }
    }
}
