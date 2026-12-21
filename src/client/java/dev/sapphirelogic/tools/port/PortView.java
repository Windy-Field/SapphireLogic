package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.List;

/** 根据服务器确认的接线绘制实体线、预览线和原版字体的端口提示 */
public final class PortView implements ClientPlayNetworking.PlayPayloadHandler<CablePacket>,
        LevelRenderEvents.CollectSubmits, HudElement, ClientPlayConnectionEvents.Disconnect {
    private final List<Cable> cables = new ArrayList<>();
    private final Map<Cable, CablePath> paths = new HashMap<>();
    private Level world;
    private Endpoint start;
    private Component hint;
    private int hintColor;

    /** 只在客户端注册，独立服务器不加载渲染类 */
    public static void initialize() {
        PortView view = new PortView();
        ClientPlayNetworking.registerGlobalReceiver(CablePacket.TYPE, view);
        ClientPlayConnectionEvents.DISCONNECT.register(view);
        LevelRenderEvents.COLLECT_SUBMITS.register(view);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, "socket"), view);
    }

    /** 离开世界后释放线路缓存，防止把旧世界保留在内存里 */
    @Override
    public void onPlayDisconnect(ClientPacketListener listener, Minecraft client) {
        world = null;
        start = null;
        hint = null;
        cables.clear();
        paths.clear();
    }

    /** 只用最新世界的数据，跨维度时清除上一个世界的线 */
    @Override
    public void receive(CablePacket packet, ClientPlayNetworking.Context context) {
        world = context.player().level();
        if (packet.reset) {
            cables.clear();
            paths.clear();
        }
        cables.addAll(packet.cables);
        start = packet.start;
    }

    /** 每帧取得准星目标，高亮和右键共用同一套插口判定 */
    @Override
    public void collectSubmits(LevelSubmitContext context) {
        Minecraft game = Minecraft.getInstance();
        hint = null;
        if (game.level == null || game.player == null) {
            return;
        }
        Vec3 camera = context.levelState().cameraRenderState.pos;
        CableMesh mesh = new CableMesh(camera);
        if (game.level == world) {
            for (Cable cable : cables) {
                drawCable(mesh, cable, camera);
            }
        }
        if (game.gui.screen() == null && game.hitResult instanceof BlockHitResult) {
            inspect(game, mesh, (BlockHitResult) game.hitResult);
        }
        mesh.dust.submit(context);
        context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugQuads(), mesh);
    }

    /** 端口信息跟随准星，移到外壳时立即消失 */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Minecraft game = Minecraft.getInstance();
        if (hint == null || game.gui.screen() != null) {
            return;
        }
        int left = graphics.guiWidth() / 2 + 11;
        int top = graphics.guiHeight() / 2 + 12;
        int width = game.font.width(hint);
        left = Math.min(left, graphics.guiWidth() - width - 8);
        graphics.fill(left - 5, top - 4, left + width + 5, top + 12, 0xEB101624);
        graphics.fill(left - 5, top - 4, left - 3, top + 12, hintColor);
        graphics.text(game.font, hint, left, top, hintColor, false);
    }

    /** 已经接好的线不依赖手持物品 */
    private void drawCable(CableMesh mesh, Cable cable, Vec3 camera) {
        if (camera.distanceToSqr(Vec3.atCenterOf(cable.source.pos)) > 96 * 96) {
            return;
        }
        Socket output = cable.source.resolve(world);
        Socket input = cable.target.resolve(world);
        if (output == null || input == null) {
            return;
        }
        Vec3 from = contact(world, cable.source.pos, output);
        Vec3 to = contact(world, cable.target.pos, input);
        int color = CableMesh.color(output.width, output.value);
        CablePath path = paths.get(cable);
        if (path == null || !path.valid(world, from, to)) {
            path = new CablePath(world, from, to);
            paths.put(cable, path);
        }
        path.draw(mesh, output.width, color);
        mesh.dust.node(from, normal(world.getBlockState(cable.source.pos)), color, 0.195);
        mesh.dust.node(to, normal(world.getBlockState(cable.target.pos)), color, 0.195);
    }

    /** 点击仍按拉杆选框判定，粉末只铺到金属底座，避免飘在手柄上 */
    private Vec3 contact(Level level, BlockPos pos, Socket socket) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LeverBlock) {
            Direction support = normal(state).getOpposite();
            return Vec3.atCenterOf(pos).relative(support, 5.0 / 16);
        }
        return socket.anchor(pos);
    }

    /** 墙面和天花板上的端点也沿着实际安装面铺粉 */
    private Direction normal(BlockState state) {
        if (state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
            AttachFace face = state.getValue(BlockStateProperties.ATTACH_FACE);
            if (face == AttachFace.WALL) {
                return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            }
            if (face == AttachFace.CEILING) {
                return Direction.DOWN;
            }
        }
        return Direction.UP;
    }

    /** 持粉末或剪刀时显示当前器件的全部可选端口 */
    private void inspect(Minecraft game, CableMesh mesh, BlockHitResult hit) {
        Player player = game.player;
        boolean dust = player.getMainHandItem().is(CableActions.dust());
        if (!dust) {
            dust = player.getOffhandItem().is(CableActions.dust());
        }
        boolean cutting = player.getMainHandItem().is(Items.SHEARS) || player.getOffhandItem().is(Items.SHEARS);
        BlockPos pos = hit.getBlockPos();
        BlockState state = game.level.getBlockState(pos);
        Socket selected = null;
        if (hit.getType() == HitResult.Type.BLOCK && state.getBlock() instanceof SocketDevice) {
            SocketDevice device = (SocketDevice) state.getBlock();
            selected = Socket.hit(state, hit, false);
            if (dust || cutting) {
                for (Socket socket : device.sockets(state)) {
                    int color = CableMesh.color(socket.width, socket.value);
                    mesh.dust.node(contact(game.level, pos, socket), normal(state), color, 0.17);
                }
            }
        }
        Socket first = null;
        if (dust && start != null && game.level == world) {
            first = start.resolve(world);
        }
        if (selected == null) {
            if (first != null) {
                Vec3 from = contact(world, start.pos, first);
                mesh.focus(from, CableMesh.READY);
                if (from.distanceTo(hit.getLocation()) <= Cable.RANGE) {
                    CablePath preview = new CablePath(world, from, hit.getLocation());
                    preview.draw(mesh, first.width, 0xA07FAFCD);
                }
            }
            return;
        }

        Endpoint point = new Endpoint(pos, state, selected.name);
        int value = selected.value;
        boolean occupied = false;
        if (selected.input && world == game.level) {
            for (Cable cable : cables) {
                if (cable.target.pos.equals(pos) && cable.target.name.equals(selected.name)) {
                    occupied = true;
                    Socket source = cable.source.resolve(world);
                    if (source != null) {
                        value = source.value;
                    }
                    break;
                }
            }
        }
        if (selected.input && !occupied && selected.side != null && selected.width == Socket.BIT) {
            if (SapphireSignal.read(game.level, pos, selected.side)) {
                value = 1;
            }
        }
        hintColor = CableMesh.FOCUS;
        String type = "out";
        if (selected.input) {
            type = "in";
        }
        hint = Component.translatable("sapphirelogic.port." + type, selected.name, selected.width, value);
        Vec3 anchor = contact(game.level, pos, selected);
        if (first != null) {
            String error = Cable.error(start, first, point, selected);
            if (occupied) {
                error = "occupied";
            }
            hintColor = CableMesh.READY;
            if (error != null) {
                hintColor = CableMesh.DENIED;
                hint = Component.translatable("sapphirelogic.port." + error);
            }
            Vec3 from = contact(world, start.pos, first);
            if (from.distanceTo(anchor) <= Cable.RANGE + 2) {
                CablePath preview;
                if (first.input) {
                    preview = new CablePath(world, anchor, from);
                } else {
                    preview = new CablePath(world, from, anchor);
                }
                preview.draw(mesh, first.width, hintColor);
            }
        }
        mesh.focus(anchor, hintColor);
    }
}
