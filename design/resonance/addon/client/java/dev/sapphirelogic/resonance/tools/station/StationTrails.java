package dev.sapphirelogic.resonance.tools.station;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 只跟踪客户端已经加载的报务员，无需每一帧搜索所有生物 */
public final class StationTrails implements ClientEntityEvents.Load, ClientEntityEvents.Unload,
        LevelRenderEvents.CollectSubmits {
    private final Map<Listener, Salvo> active = new HashMap<>();

    /** 使用场景绘制接口，关闭粒子不会同时关闭弹体和落点标线 */
    public static void register() {
        StationTrails trails = new StationTrails();
        ClientEntityEvents.ENTITY_LOAD.register(trails);
        ClientEntityEvents.ENTITY_UNLOAD.register(trails);
        LevelRenderEvents.COLLECT_SUBMITS.register(trails);
    }

    /** 只保留持有弹道快照的实体 */
    @Override
    public void onLoad(Entity entity, ClientLevel level) {
        if (entity instanceof Listener boss) {
            active.put(boss, new Salvo());
        }
    }

    /** 实体不再受客户端跟踪时立即停止绘制 */
    @Override
    public void onUnload(Entity entity, ClientLevel level) {
        active.remove(entity);
    }

    /** 起点、落点和起飞时间都来自同一份服务器记录，绘制阶段只读取不可变坐标 */
    @Override
    public void collectSubmits(LevelSubmitContext context) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || active.isEmpty()) {
            return;
        }
        Vec3 camera = context.levelState().cameraRenderState.pos;
        double time = level.getGameTime() + context.levelState().worldPartialTicks;
        for (Listener boss : active.keySet()) {
            if (boss.level() != level || boss.isRemoved()) {
                continue;
            }
            Salvo salvo = active.get(boss);
            double age = time - boss.shots.start();
            boolean emergency = boss.phase() == Phase.DISTRESS;
            if (boss.shots.count() > 0 && age < ListenerVolley.FLIGHT) {
                salvo.update(level, boss, age);
                double progress = age / ListenerVolley.FLIGHT;
                for (int index = 0; index < salvo.paths.size(); index = index + 1) {
                    BlastPath path = salvo.paths.get(index);
                    boolean guided = boss.shots.tracking(index) && age < ListenerVolley.TRACK_TICKS;
                    var shell = new BlastShape(boss.shots.origin(), path, camera, progress, emergency, guided);
                    context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugQuads(), shell);
                }
            } else if (emergency && salvo.fired == boss.shots.start()) {
                salvo.burst(context, camera, age - ListenerVolley.FLIGHT);
            }
        }
    }

    /** 每台机器只保留最近一组导弹，换组或卸载时整体释放 */
    private static final class Salvo {
        final List<BlastPath> paths = new ArrayList<>();
        private long fired = -1;

        /** 只在原定命中时刻绘制短暂的喷射效果，战斗取消时不留下假爆炸 */
        void burst(LevelSubmitContext context, Vec3 camera, double elapsed) {
            if (elapsed < 0 || elapsed >= BlastBurst.LENGTH) {
                return;
            }
            for (BlastPath path : paths) {
                Vec3 center = ListenerVolley.center(path.floor().target).subtract(camera);
                var burst = new BlastBurst(center, elapsed);
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugQuads(), burst);
            }
        }

        /** 追踪时沿用原来的轨迹和时钟，在锁定后仍接收最后一份落点坐标 */
        void update(ClientLevel level, Listener boss, double age) {
            if (fired != boss.shots.start() || paths.size() != boss.shots.count()) {
                fired = boss.shots.start();
                paths.clear();
                for (int index = 0; index < boss.shots.count(); index = index + 1) {
                    paths.add(new BlastPath(level, boss.shots.target(index)));
                }
                return;
            }
            for (int index = 0; index < paths.size() && index < ListenerVolley.MAX_GUIDED; index = index + 1) {
                paths.get(index).update(level, boss.shots.target(index), age);
            }
        }
    }
}
