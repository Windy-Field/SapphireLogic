package dev.rubylogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 只连接同类线路，四个方向分别判断，交叉口和拐角自然形成 */
final class WireLayout {
    /** 返回当前落点的完整连接状态，不修改世界中的任何方块 */
    BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos ceiling = pos.above();
        BlockState above = level.getBlockState(ceiling);
        boolean canClimb = !above.isRedstoneConductor(level, ceiling);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            EnumProperty<RedstoneSide> property = RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(side);
            RedstoneSide connection = findSide(state, level, pos, side, canClimb);
            state = state.setValue(property, connection);
        }
        return state;
    }

    /** 通知台阶上下的同类线路，拆掉一端时也要让另一端断开 */
    void notifySteps(BlockState state, LevelAccessor level, BlockPos pos, int flags, int limit) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            Direction back = side.getOpposite();
            notifyWire(state, level, next.above(), back, flags, limit);
            notifyWire(state, level, next.below(), back, flags, limit);
        }
    }

    /** 同层直接相连，上台阶要留出上方空间，下台阶要留出侧面空间 */
    private RedstoneSide findSide(BlockState state, LevelReader level, BlockPos pos, Direction side,
                                  boolean canClimb) {
        BlockPos next = pos.relative(side);
        BlockState neighbor = level.getBlockState(next);
        if (neighbor.is(state.getBlock())) {
            return RedstoneSide.SIDE;
        }
        if (canClimb && level.getBlockState(next.above()).is(state.getBlock())) {
            if (neighbor.isFaceSturdy(level, next, side.getOpposite())) {
                return RedstoneSide.UP;
            }
            return RedstoneSide.SIDE;
        }
        if (!neighbor.isRedstoneConductor(level, next) && level.getBlockState(next.below()).is(state.getBlock())) {
            return RedstoneSide.SIDE;
        }
        return RedstoneSide.NONE;
    }

    /** 让原版的邻居更新队列处理变化，避免手动递归修改整段线路 */
    private void notifyWire(BlockState state, LevelAccessor level, BlockPos target, Direction back,
                            int flags, int limit) {
        if (!level.getBlockState(target).is(state.getBlock())) {
            return;
        }
        BlockPos neighbor = target.relative(back);
        BlockState neighborState = level.getBlockState(neighbor);
        level.neighborShapeChanged(back, target, neighbor, neighborState, flags, limit);
    }
}
