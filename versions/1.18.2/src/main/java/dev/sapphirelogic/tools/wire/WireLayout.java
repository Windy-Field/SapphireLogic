package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 连接同类线路和兼容端口，四个方向分别判断，交叉口和拐角自然形成 */
final class WireLayout {
    /** 返回当前落点的完整连接状态，不修改世界中的任何方块 */
    BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            EnumProperty<RedstoneSide> property = RedStoneWireBlock.PROPERTY_BY_DIRECTION.get(side);
            RedstoneSide connection = findSide(level, pos, side);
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

    /** 传输和外观都使用这里找到的线段，避免隔着实心方块供电 */
    static BlockPos wireNeighbor(LevelReader level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        if (!SapphireSignal.loaded(level, next)) {
            return null;
        }
        BlockState neighbor = level.getBlockState(next);
        if (neighbor.getBlock() instanceof SapphireWireBlock) {
            return next;
        }
        BlockPos ceiling = pos.above();
        BlockState above = level.getBlockState(ceiling);
        if (!above.isRedstoneConductor(level, ceiling) && !neighbor.isAir()) {
            BlockPos upper = next.above();
            if (level.getBlockState(upper).getBlock() instanceof SapphireWireBlock) {
                return upper;
            }
        }
        if (!neighbor.isRedstoneConductor(level, next)) {
            BlockPos lower = next.below();
            if (level.getBlockState(lower).getBlock() instanceof SapphireWireBlock) {
                return lower;
            }
        }
        return null;
    }

    /** 先沿台阶接线，再检查相邻设备有没有朝向自己的端口 */
    private RedstoneSide findSide(LevelReader level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        if (!SapphireSignal.loaded(level, next)) {
            return RedstoneSide.NONE;
        }
        BlockState neighbor = level.getBlockState(next);
        BlockPos wire = wireNeighbor(level, pos, side);
        if (wire != null) {
            if (wire.getY() > pos.getY() && neighbor.isFaceSturdy(level, next, side.getOpposite())) {
                return RedstoneSide.UP;
            }
            return RedstoneSide.SIDE;
        }
        if (neighbor.getBlock() instanceof WirePort) {
            WirePort port = (WirePort) neighbor.getBlock();
            if (port.connects(neighbor, side.getOpposite())) {
                return RedstoneSide.SIDE;
            }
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
        // 1.18.2 没有后续版本的邻居队列入口，按原版规则计算形状并写回
        BlockState existing = level.getBlockState(target);
        BlockState updated = existing.updateShape(back, neighborState, level, target, neighbor);
        net.minecraft.world.level.block.Block.updateOrDestroy(existing, updated, level, target, flags, limit);
    }
}
