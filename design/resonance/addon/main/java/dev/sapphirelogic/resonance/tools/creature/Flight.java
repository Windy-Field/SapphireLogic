package dev.sapphirelogic.resonance.tools.creature;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** 飞鸟共用的转向和避障。只挑已加载的空地，位移仍交给原版碰撞处理 */
public final class Flight {
    private final Mob bird;
    private final double speed;
    private Vec3 waypoint;
    private int nextTurn;

    /** 巡航速度以每刻移动的格数表示 */
    public Flight(Mob bird, double speed) {
        this.bird = bird;
        this.speed = speed;
        bird.setNoGravity(true);
    }

    /** 隔一段时间选择新落点，撞到树干或岩壁时提前转弯 */
    public void wander(ServerLevel level, int altitude) {
        if (waypoint == null || bird.tickCount >= nextTurn || bird.horizontalCollision || bird.verticalCollision) {
            waypoint = nextPoint(level, altitude);
            nextTurn = bird.tickCount + 40 + bird.getRandom().nextInt(45);
        }
        approach(waypoint, speed);
    }

    /** 距目标不足一格时减速，防止在花冠上方来回穿梭 */
    public void approach(Vec3 goal, double maximum) {
        Vec3 offset = goal.subtract(bird.position());
        if (offset.horizontalDistanceSqr() > 0.0025) {
            face(offset);
        }
        double distance = offset.length();
        double pace = Math.min(maximum, distance * 0.24);
        steer(offset.normalize().scale(pace));
    }

    /** 用世界坐标的方向确定整个身体的朝向 */
    public void face(Vec3 offset) {
        float yaw = (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
        bird.setYRot(yaw);
        bird.setYBodyRot(yaw);
        bird.setYHeadRot(yaw);
    }

    /** 速度逐渐接近目标值，接触水面时优先抬升 */
    public void steer(Vec3 speed) {
        if (!bird.isNoGravity()) {
            bird.setNoGravity(true);
        }
        if (bird.isInWater() || bird.onGround()) {
            speed = speed.add(0, 0.18, 0);
        }
        Vec3 movement = bird.getDeltaMovement().lerp(speed, 0.45);
        bird.setDeltaMovement(movement);
        bird.resetFallDistance();
    }

    /** 在当前高度附近寻找可见地面，避免鸟一直爬升到云层 */
    private Vec3 nextPoint(ServerLevel level, int altitude) {
        var random = bird.getRandom();
        for (int attempt = 0; attempt < 6; attempt = attempt + 1) {
            BlockPos target = bird.blockPosition().offset(random.nextInt(13) - 6, 3, random.nextInt(13) - 6);
            if (!SapphireSignal.loaded(level, target)) {
                continue;
            }
            int descent = 0;
            while (descent < altitude + 9 && level.isEmptyBlock(target.below())) {
                target = target.below();
                descent = descent + 1;
            }
            target = target.above(altitude - 1 + random.nextInt(2));
            if (level.isEmptyBlock(target) && level.isEmptyBlock(target.above())) {
                return Vec3.atCenterOf(target);
            }
        }
        return bird.position().add(0, 0.5, 0);
    }
}
