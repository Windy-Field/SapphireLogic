package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.world.phys.Vec3;

/** 用连续几刻的瞄准点估算水平速度，导弹和双钩都用这条轨迹预判 */
final class TargetMotion {
    private static final double NEW_WEIGHT = 0.52;
    private static final double MAX_STEP = 1.5;
    private static final double MAX_LEAD = 8;
    private static final double MIN_SPEED = 0.055;
    private Vec3 previous;
    private Vec3 speed = Vec3.ZERO;

    /** 只看水平方向，跳跃不会让瞄准点悬空，传送也不会算成冲刺 */
    void observe(Vec3 aim) {
        if (previous == null) {
            previous = aim;
            return;
        }
        Vec3 step = new Vec3(aim.x - previous.x, 0, aim.z - previous.z);
        previous = aim;
        if (step.lengthSqr() > MAX_STEP * MAX_STEP) {
            speed = Vec3.ZERO;
        } else if (speed.dot(step) < 0) {
            // 玩家突然折返时立刻舍弃原方向，避免两段速度相互抵消
            speed = step;
        } else {
            speed = speed.lerp(step, NEW_WEIGHT);
        }
    }

    /** 从当前瞄准点向前推算剩余飞行时间内的位移，站定时交给各武器使用备用落点 */
    Vec3 lead(int remaining) {
        if (remaining <= 0 || speed.lengthSqr() < MIN_SPEED * MIN_SPEED) {
            return Vec3.ZERO;
        }
        Vec3 travel = speed.scale(remaining);
        if (travel.lengthSqr() > MAX_LEAD * MAX_LEAD) {
            return travel.normalize().scale(MAX_LEAD);
        }
        return travel;
    }
}
