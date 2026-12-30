package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 保存转速变化的起点。用经过的游戏刻和不足一刻的时间计算实际转角 */
public final class RotaryMotion {
    private static final double RAMP_TICKS = 16.0;
    private static final double CRUISE = 3.0;
    private long start;
    private double startAngle;
    private double startSpeed;
    private double target;

    /** 启停或反转时从当前角度和速度出发，避免相位突然跳回零 */
    public void turn(long tick, int direction) {
        double next = CRUISE * Math.signum(direction);
        if (next == target) {
            return;
        }
        double phase = degrees(tick);
        double velocity = speed(tick);
        startAngle = phase % 1440;
        startSpeed = velocity;
        start = tick;
        target = next;
    }

    /** 以平滑曲线切换速度，在过渡两端让加速度回到零 */
    public double speed(double time) {
        double progress = Math.clamp((time - start) / RAMP_TICKS, 0.0, 1.0);
        double blend = progress * progress * (3 - 2 * progress);
        return startSpeed + (target - startSpeed) * blend;
    }

    /** 过渡段对速度曲线求面积，之后匀速转动，低帧率和高帧率都以同一时刻为准 */
    public double degrees(double time) {
        double elapsed = Math.max(0, time - start);
        double ramp = Math.min(elapsed, RAMP_TICKS);
        double progress = ramp / RAMP_TICKS;
        double area = progress * progress * progress * (1 - 0.5 * progress);
        double transition = startSpeed * ramp + (target - startSpeed) * RAMP_TICKS * area;
        return startAngle + transition + target * (elapsed - ramp);
    }

    /** 只保存过渡起点和目标值，无须把每帧角度发给玩家 */
    public void write(ValueOutput output) {
        output.putLong("SpinStart", start);
        output.putDouble("StartAngle", startAngle);
        output.putDouble("StartSpeed", startSpeed);
        output.putDouble("TargetSpeed", target);
    }

    /** 读档或中途看见机器时使用同一条运动曲线 */
    public void read(ValueInput input) {
        start = input.getLongOr("SpinStart", 0);
        startAngle = input.getDoubleOr("StartAngle", 0);
        startSpeed = input.getDoubleOr("StartSpeed", 0);
        target = input.getDoubleOr("TargetSpeed", 0);
    }
}
