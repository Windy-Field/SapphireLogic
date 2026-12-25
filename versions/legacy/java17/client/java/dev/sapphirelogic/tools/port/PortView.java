package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlas;

import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.List;

/** 根据服务器确认的接线绘制实体线、预览线和原版字体的端口提示 */
public final class PortView implements ClientPlayNetworking.PlayChannelHandler,
        WorldRenderEvents.AfterEntities, HudRenderCallback, ClientPlayConnectionEvents.Disconnect,
        UseBlockCallback, UseItemCallback {
    private static final int DRAW_DISTANCE = 96;
    private static final int HINT_BACKGROUND = 0xEB101624;
    private final List<Cable> cables = new ArrayList<>();
    private final Map<Cable, CablePath> paths = new HashMap<>();
    private Level world;
    private Endpoint start;
    private CablePick pick;
    private Component hint;
    private int hintColor;

    /** 只在客户端注册，独立服务器不加载渲染类 */
    public static void initialize() {
        PortView view = new PortView();
        UseBlockCallback.EVENT.register(view);
        UseItemCallback.EVENT.register(view);
        ClientPlayNetworking.registerGlobalReceiver(CablePacket.TYPE, view);
        ClientPlayConnectionEvents.DISCONNECT.register(view);
        WorldRenderEvents.AFTER_ENTITIES.register(view);
        HudRenderCallback.EVENT.register(view);
    }

    /** 离开世界后释放线路缓存，防止把旧世界保留在内存里 */
    @Override
    public void onPlayDisconnect(ClientPacketListener listener, Minecraft client) {
        world = null;
        pick = null;
        start = null;
        hint = null;
        cables.clear();
        paths.clear();
    }

    /** 只用最新世界的数据，跨维度时清除上一个世界的线 */
    @Override
    public void receive(Minecraft game, ClientPacketListener listener, FriendlyByteBuf buffer, PacketSender sender) {
        CablePacket packet = CablePacket.decode(buffer);
        game.execute(new ApplyPacket(game, listener, packet));
    }

    /** 旧版网络回调不在渲染线程上，等主线程确认连接仍有效后才修改画面 */
    private final class ApplyPacket implements Runnable {
        private final Minecraft game;
        private final ClientPacketListener listener;
        private final CablePacket packet;

        /** 只保留已读出的数据，回调结束后不再使用网络缓冲区 */
        private ApplyPacket(Minecraft game, ClientPacketListener listener, CablePacket packet) {
            this.game = game;
            this.listener = listener;
            this.packet = packet;
        }

        /** 已经退出世界时忽略迟到的消息 */
        @Override
        public void run() {
            if (game.getConnection() == listener && game.level != null) {
                updateCables(game.level, packet);
            }
        }
    }

    /** 首包先清空旧线，后续包继续追加 */
    private void updateCables(Level level, CablePacket packet) {
        world = level;
        if (packet.reset) {
            pick = null;
            cables.clear();
            paths.clear();
        }
        cables.addAll(packet.cables);
        start = packet.start;
    }

    /** 每帧取得准星目标，高亮和右键共用同一套插口判定 */
    @Override
    public void afterEntities(WorldRenderContext context) {
        Minecraft game = Minecraft.getInstance();
        hint = null;
        if (game.level == null || game.player == null) {
            return;
        }
        Vec3 camera = context.camera().getPosition();
        CableMesh mesh = new CableMesh(camera);
        pick = null;
        if (game.level == world) {
            if (game.screen == null && holdingShears(game.player)) {
                pick = new CablePick(game.player);
            }
            for (Cable cable : cables) {
                drawCable(mesh, cable, camera);
            }
        }
        if (game.screen == null && game.hitResult instanceof BlockHitResult) {
            BlockHitResult hit = (BlockHitResult) game.hitResult;
            if (pick != null && pick.cable() != null && !onSocket(hit)) {
                hintColor = CableMesh.DENIED;
                hint = Component.translatable("sapphirelogic.port.shear");
                mesh.highlight(paths.get(pick.cable()), hintColor);
            } else {
                inspect(game, mesh, hit);
            }
        }
        MultiBufferSource buffers = context.consumers();
        if (buffers != null && context.matrixStack() != null) {
            PoseStack.Pose pose = context.matrixStack().last();
            RenderType texture = RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS);
            mesh.dust.render(pose, buffers.getBuffer(texture));
            mesh.render(pose, buffers.getBuffer(RenderType.debugQuads()));
        }
    }

    /** 剪刀指向悬空线时让原版发送使用物品的数据包 */
    @Override
    public InteractionResultHolder<ItemStack> interact(Player player, Level level, InteractionHand hand) {
        InteractionResult result = targetLine(player, level, hand);
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    /** 只有剪刀确实选中线段时才接管点击 */
    private InteractionResult targetLine(Player player, Level level, InteractionHand hand) {
        if (level == world && !player.isSpectator() && player.getItemInHand(hand).is(Items.SHEARS)
                && pick != null && pick.cable() != null) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** 贴地线后面是方块，和悬空线使用相同的选取结果 */
    @Override
    public InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        return targetLine(player, level, hand);
    }

    /** 瞄准插口时保留原来的整组拆线操作 */
    private boolean onSocket(BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockState state = world.getBlockState(hit.getBlockPos());
        return Socket.hit(state, hit, true) != null;
    }

    /** 任意一只手都能拿剪刀 */
    private boolean holdingShears(Player player) {
        return player.getMainHandItem().is(Items.SHEARS) || player.getOffhandItem().is(Items.SHEARS);
    }

    /** 端口信息跟随准星，移到外壳时立即消失 */
    @Override
    public void onHudRender(GuiGraphics graphics, float partialTick) {
        Minecraft game = Minecraft.getInstance();
        if (hint == null || game.screen != null) {
            return;
        }
        int left = graphics.guiWidth() / 2 + 11;
        int top = graphics.guiHeight() / 2 + 12;
        int width = game.font.width(hint);
        left = Math.min(left, graphics.guiWidth() - width - 8);
        graphics.fill(left - 5, top - 4, left + width + 5, top + 12, HINT_BACKGROUND);
        graphics.fill(left - 5, top - 4, left - 3, top + 12, hintColor);
        graphics.drawString(game.font, hint, left, top, hintColor, false);
    }

    /** 已经接好的线不依赖手持物品 */
    private void drawCable(CableMesh mesh, Cable cable, Vec3 camera) {
        if (camera.distanceToSqr(Vec3.atCenterOf(cable.source.pos)) > DRAW_DISTANCE * DRAW_DISTANCE) {
            return;
        }
        Socket output = cable.source.resolve(world);
        Socket input = cable.target.resolve(world);
        if (output == null || input == null) {
            return;
        }
        Vec3 from = CablePath.contact(world, cable.source.pos, output);
        Vec3 to = CablePath.contact(world, cable.target.pos, input);
        int color = CableMesh.color(output.width, output.value);
        CablePath path = paths.get(cable);
        if (path == null || !path.valid(world, from, to)) {
            path = new CablePath(world, from, to);
            paths.put(cable, path);
        }
        if (path.problem() != null) {
            color = CableMesh.color(output.width, 0);
        } else {
            mesh.draw(path, output.width, color);
            if (pick != null) {
                pick.test(cable, path);
            }
        }
        mesh.contact(from, world.getBlockState(cable.source.pos), color);
        mesh.contact(to, world.getBlockState(cable.target.pos), color);
    }

    /** 路径无效时不画穿过障碍物的预览线 */
    private void blockedHint(String problem) {
        hintColor = CableMesh.DENIED;
        hint = Component.translatable("sapphirelogic.port." + problem);
    }

    /** 存档保留端口编号，玩家看到的是当前语言的端口名称 */
    private Component socketName(Socket socket) {
        if (socket.name.equals("BIT")) {
            return Component.translatable("sapphirelogic.port.bit_name");
        }
        if (socket.name.equals("BUS")) {
            return Component.translatable("sapphirelogic.port.bus_name");
        }
        return Component.literal(socket.name);
    }

    /** 先判断手持物品和准星位置，再分别处理空白处与已选插口 */
    private void inspect(Minecraft game, CableMesh mesh, BlockHitResult hit) {
        Player player = game.player;
        CableMaterial material = CableMaterial.held(player.getMainHandItem());
        if (material == CableMaterial.NONE) {
            material = CableMaterial.held(player.getOffhandItem());
        }
        boolean cutting = holdingShears(player);
        if (material == CableMaterial.NONE && !cutting) {
            return;
        }

        Socket first = null;
        if (material != CableMaterial.NONE && start != null && game.level == world) {
            first = start.resolve(world);
        }
        BlockState state = game.level.getBlockState(hit.getBlockPos());
        Socket selected = findSocket(game.level, mesh, hit, state, cutting);
        if (selected == null) {
            if (first != null) {
                previewToCursor(mesh, first, hit.getLocation());
            }
            return;
        }

        Endpoint point = new Endpoint(hit.getBlockPos(), state, selected.name);
        Cable incoming = incomingCable(game.level, point, selected);
        Vec3 anchor = CablePath.contact(game.level, point.pos, selected);
        boolean showHint = ((SocketDevice) state.getBlock()).showSocketHint();
        CableMaterial needed = CableMaterial.required(selected);
        if (showHint && !cutting && material != needed) {
            blockedHint(needed.hint);
        } else {
            describeSocket(game.level, point, selected, incoming);
            if (first != null) {
                previewConnection(mesh, first, point, selected, anchor, incoming != null);
            }
        }
        if (showHint) {
            mesh.focus(anchor, CablePath.normal(state), hintColor);
        } else {
            hint = null;
        }
    }

    /** 只在确实瞄准设备时绘制接点，蓝宝石块可以隐藏提示并继续接线 */
    private Socket findSocket(Level level, CableMesh mesh, BlockHitResult hit, BlockState state, boolean cutting) {
        if (hit.getType() != HitResult.Type.BLOCK || !(state.getBlock() instanceof SocketDevice)) {
            return null;
        }
        SocketDevice device = (SocketDevice) state.getBlock();
        if (device.showSocketHint()) {
            for (Socket socket : device.sockets(state)) {
                Vec3 point = CablePath.contact(level, hit.getBlockPos(), socket);
                mesh.contact(point, state, CableMesh.color(socket.width, socket.value));
            }
        }
        return Socket.hit(state, hit, cutting);
    }

    /** 同一个输入最多接一根线，输出端不需要查找来源 */
    private Cable incomingCable(Level level, Endpoint point, Socket selected) {
        if (!selected.input || level != world) {
            return null;
        }
        for (Cable cable : cables) {
            if (point.matches(cable.target)) {
                return cable;
            }
        }
        return null;
    }

    /** 已接线时读线缆的来源，否则读取相邻粉末或插口本身的状态 */
    private void describeSocket(Level level, Endpoint point, Socket selected, Cable incoming) {
        int value = selected.value;
        if (incoming != null) {
            CablePath path = paths.get(incoming);
            if (path != null && path.problem() != null) {
                blockedHint(path.problem());
                return;
            }
            Socket source = incoming.source.resolve(level);
            if (source != null) {
                value = source.value;
            }
        } else if (selected.input && selected.side != null && selected.width == Socket.BIT) {
            if (SapphireSignal.read(level, point.pos, selected.side)) {
                value = 1;
            }
        }
        String key = "sapphirelogic.port.out";
        if (selected.input) {
            key = "sapphirelogic.port.in";
        }
        hintColor = CableMesh.FOCUS;
        hint = Component.translatable(key, socketName(selected), selected.width, value);
    }

    /** 尚未瞄准第二个插口时，预览线跟随准星 */
    private void previewToCursor(CableMesh mesh, Socket first, Vec3 cursor) {
        Vec3 from = CablePath.contact(world, start.pos, first);
        BlockState state = world.getBlockState(start.pos);
        SocketDevice device = (SocketDevice) state.getBlock();
        if (device.showSocketHint()) {
            mesh.focus(from, CablePath.normal(state), CableMesh.READY);
        }
        if (from.distanceTo(cursor) <= Cable.RANGE) {
            CablePath path = new CablePath(world, from, cursor);
            if (path.problem() == null) {
                mesh.draw(path, first.width, CableMesh.PREVIEW);
            } else {
                blockedHint(path.problem());
            }
        }
    }

    /** 与服务端一样按输出到输入的方向走线，优先提示插口本身的问题 */
    private void previewConnection(CableMesh mesh, Socket first, Endpoint point, Socket selected,
                                   Vec3 anchor, boolean occupied) {
        String error = Cable.error(start, first, point, selected);
        if (occupied) {
            error = "occupied";
        }
        hintColor = CableMesh.READY;
        if (error != null) {
            blockedHint(error);
        }
        Vec3 from = CablePath.contact(world, start.pos, first);
        // 射程按方块坐标判断，画线时额外留出两端触点在方块内的偏移
        if (from.distanceTo(anchor) > Cable.RANGE + 2) {
            return;
        }
        CablePath path;
        if (first.input) {
            path = new CablePath(world, anchor, from);
        } else {
            path = new CablePath(world, from, anchor);
        }
        if (path.problem() == null) {
            mesh.draw(path, first.width, hintColor);
        } else if (error == null) {
            blockedHint(path.problem());
        }
    }
}
