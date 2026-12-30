package dev.sapphirelogic.tools.signal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** 需要等待一个游戏刻的蓝晶元件。采样只能读取输入，提交时才允许改变世界 */
public interface TimedDevice {
    /** 按当前的所有输入计算下一次要显示和输出的方块状态 */
    BlockState sample(ServerLevel level, BlockPos pos, BlockState state);

    /** 预约真正到期时才推进内部记录，普通逻辑门直接使用采样结果 */
    default BlockState advance(ServerLevel level, BlockPos pos, BlockState previous, BlockState sampled) {
        return sampled;
    }

    /** 只有能构成交叉互锁的抑制输出需要检查反馈 */
    default boolean inhibits(BlockState state) {
        return false;
    }

    /** 默认沿用原版的邻居通知。带红石输出的设备还要通知支撑块另一侧 */
    default void publish(ServerLevel level, BlockPos pos, BlockState next) {
        level.setBlockAndUpdate(pos, next);
    }
}
