package dev.sapphirelogic.resonance.content.power;

import dev.sapphirelogic.resonance.tools.engineering.Transmission;
import dev.sapphirelogic.resonance.tools.power.PowerBuffer;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** 电动机需要控制线保持通电，断开开关后保留余电 */
public final class MotorUnit extends PowerUnit {
    public static final int COST = 8;
    private boolean enabled;

    /** 铜口只能输入，轴只传递运动，二者不能接成自供电回路 */
    MotorUnit(BlockPos pos, BlockState state) {
        super(pos, state, PowerBuffer.Mode.SINK);
    }

    /** 邻居变化或区块恢复后读一次实际开关位置 */
    @Override
    protected void inspect(ServerLevel level) {
        enabled = control(level);
    }

    /** 逐刻付清耗电才转动，只在启停时通知同轴设备 */
    @Override
    protected void work(ServerLevel level) {
        int speed = 0;
        if (enabled && buffer().consume(COST)) {
            speed = 1;
            converted(COST);
        }
        int previous = stage();
        rotate(level, true, speed);
        if (stage() != previous) {
            Transmission.changed(level, worldPosition, front().getClockWise().getAxis());
        }
    }
}
