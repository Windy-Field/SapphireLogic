package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** 寄存器前后的并排直线各传一位，普通粉线仍可自由转弯和分叉 */
final class RegisterLanes {
    /** 从两条相邻粉线的中缝向两头查找，正反方向查询必须得到相同结果 */
    static boolean separated(LevelReader level, BlockPos first, BlockPos second, Direction across) {
        if (!across.getAxis().isHorizontal()) {
            return false;
        }
        Direction forward = across.getClockWise();
        if (endsAtDataPins(level, first, second, forward)) {
            return true;
        }
        return endsAtDataPins(level, first, second, forward.getOpposite());
    }

    /** 只沿连续并排的两根平地粉线寻找数据口，遇到缺口或未加载区块就停下 */
    private static boolean endsAtDataPins(LevelReader level, BlockPos first, BlockPos second, Direction along) {
        BlockPos left = first.relative(along);
        BlockPos right = second.relative(along);
        while (SapphireSignal.loaded(level, left) && SapphireSignal.loaded(level, right)) {
            BlockState leftState = level.getBlockState(left);
            BlockState rightState = level.getBlockState(right);
            boolean firstPin = dataPin(leftState, along);
            boolean secondPin = dataPin(rightState, along);
            if (firstPin && secondPin) {
                return true;
            }
            // 独立的一位仍能转弯，拆掉一排的中间位时要防止残线跨过缺口
            if (firstPin) {
                return acrossGap(level, left, right, along);
            }
            if (secondPin) {
                return acrossGap(level, right, left, along);
            }
            if (!(leftState.getBlock() instanceof SapphireWireBlock)
                    || !(rightState.getBlock() instanceof SapphireWireBlock)) {
                return false;
            }
            left = left.relative(along);
            right = right.relative(along);
        }
        return false;
    }

    /** 从存储位经过一格缺口向外看，检查缺口另一侧是否还有数据端 */
    private static boolean acrossGap(LevelReader level, BlockPos cell, BlockPos gap, Direction along) {
        BlockPos far = gap.offset(gap.subtract(cell));
        return SapphireSignal.loaded(level, far) && dataPin(level.getBlockState(far), along);
    }

    /** 只隔离 D 和 Q 所在轴线，时钟和复位仍允许分支 */
    private static boolean dataPin(BlockState state, Direction along) {
        if (!(state.getBlock() instanceof MemoryBoard)) {
            return false;
        }
        return state.getValue(MemoryBoard.FRONT).getAxis() == along.getAxis();
    }
}
