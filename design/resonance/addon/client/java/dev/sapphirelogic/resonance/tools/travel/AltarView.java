package dev.sapphirelogic.resonance.tools.travel;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** 只绘制服务器正在蓄能的祭坛，附近没有人使用时不查方块、不提交光束 */
public final class AltarView implements ClientPlayNetworking.PlayPayloadHandler<AltarLight>,
        LevelRenderEvents.CollectSubmits, ClientPlayConnectionEvents.Disconnect {
    private static final int RANGE = 80;
    private static final int LIFETIME = AltarLight.REFRESH * 3;
    private final Map<BlockPos, Glow> active = new HashMap<>();
    private Level level;

    /** 客户端独立注册，专用服务器不需要加载任何绘图类型 */
    public static void register() {
        AltarView view = new AltarView();
        ClientPlayNetworking.registerGlobalReceiver(AltarLight.TYPE, view);
        LevelRenderEvents.COLLECT_SUBMITS.register(view);
        ClientPlayConnectionEvents.DISCONNECT.register(view);
    }

    /** 只在收到状态变化或低频保活消息时确认柱顶的位置 */
    @Override
    public void receive(AltarLight packet, ClientPlayNetworking.Context context) {
        Level current = context.player().level();
        if (level != current) {
            active.clear();
            level = current;
        }
        if (packet.beats == AltarLight.STOP) {
            active.remove(packet.center);
            return;
        }
        Glow glow = active.get(packet.center);
        if (glow == null) {
            glow = new Glow(level.getGameTime());
            active.put(packet.center, glow);
        }
        glow.update(level, packet);
    }

    /** 切换世界或离开跟踪距离时，旧光束不能留在下一个世界 */
    @Override
    public void collectSubmits(LevelSubmitContext context) {
        if (level == null) {
            return;
        }
        // 最后一束光熄灭后也要释放旧世界，避免跨维度时一直保留它的区块
        if (active.isEmpty() || Minecraft.getInstance().level != level) {
            active.clear();
            level = null;
            return;
        }
        Vec3 camera = context.levelState().cameraRenderState.pos;
        double time = level.getGameTime() + context.levelState().worldPartialTicks;
        Iterator<Map.Entry<BlockPos, Glow>> entries = active.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<BlockPos, Glow> entry = entries.next();
            Glow glow = entry.getValue();
            Vec3 center = Vec3.atCenterOf(entry.getKey());
            if (time - glow.refresh > LIFETIME || !level.hasChunkAt(entry.getKey())) {
                entries.remove();
            } else if (center.distanceToSqr(camera) <= RANGE * RANGE) {
                AltarBeams mesh = new AltarBeams(center.subtract(camera), glow.radius, glow.height,
                        glow.beats, time - glow.start);
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lightning(), mesh);
            }
        }
    }

    /** 断开连接后没有可复用的光束 */
    @Override
    public void onPlayDisconnect(ClientPacketListener listener, Minecraft client) {
        active.clear();
        level = null;
    }

    /** 大遗迹和村落祭坛从柱顶出光，简易祭坛从四角火把出光 */
    private static final class Glow {
        private static final int[] SIGNS = {-1, 1};
        private final long start;
        private long refresh;
        private int beats;
        private int radius;
        private double height;

        /** 保留首次收到消息的时刻，后续更新不重播亮起动画 */
        private Glow(long start) {
            this.start = start;
        }

        /** 柱顶海晶灯上方一格的蓝玻璃是光束起点 */
        private void update(Level level, AltarLight packet) {
            refresh = level.getGameTime();
            beats = packet.beats;
            radius = 1;
            height = 1.2;
            if (hasPillars(level, packet.center, 5, 10)) {
                radius = 5;
                height = 11;
            } else if (hasPillars(level, packet.center, 3, 5)) {
                radius = 3;
                height = 6;
            }
        }

        /** 柱子损坏时回退到火把，避免光束凭空出现 */
        private boolean hasPillars(Level level, BlockPos center, int distance, int rise) {
            for (int east : SIGNS) {
                for (int south : SIGNS) {
                    BlockPos lamp = center.offset(east * distance, rise, south * distance);
                    if (!level.hasChunkAt(lamp) || !level.getBlockState(lamp).is(Blocks.SEA_LANTERN)
                            || !level.getBlockState(lamp.above()).is(Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE))) {
                        return false;
                    }
                }
            }
            return true;
        }
    }
}
