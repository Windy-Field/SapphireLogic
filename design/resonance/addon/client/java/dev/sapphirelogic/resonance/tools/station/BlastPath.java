package dev.sapphirelogic.resonance.tools.station;

import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** 地面标线始终指向服务器的实际落点，空中的弹体在新旧方向之间平滑转弯 */
final class BlastPath {
    private static final double TURN_TICKS = 2;
    private BlastFloor floor;
    private Vec3 previous;
    private Vec3 destination;
    private double changed;

    /** 中途才看到导弹的玩家直接使用此刻的瞄准点 */
    BlastPath(ClientLevel level, BlockPos target) {
        floor = new BlastFloor(level, target);
        destination = ListenerVolley.center(target);
        previous = destination;
    }

    /** 只有落点跨格时才重新检查地板，转向途中收到新坐标就从当前位置接着转 */
    void update(ClientLevel level, BlockPos target, double age) {
        if (floor.target.equals(target)) {
            return;
        }
        previous = aim(age);
        changed = age;
        destination = ListenerVolley.center(target);
        floor = new BlastFloor(level, target);
    }

    /** 取当前地板快照供地面预警和爆炸共用 */
    BlastFloor floor() {
        return floor;
    }

    /** 只插值弹体的朝向，最后一秒完全沿锁定的弹道飞行 */
    Vec3 aim(double age) {
        double lock = ListenerVolley.TRACK_TICKS;
        if (age >= lock || changed >= lock || previous.equals(destination)) {
            return destination;
        }
        double duration = Math.min(TURN_TICKS, lock - changed);
        double progress = Math.clamp((age - changed) / duration, 0, 1);
        double smooth = progress * progress * (3 - 2 * progress);
        return previous.lerp(destination, smooth);
    }
}
