package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 连接同类线路和兼容端口，四个方向分别判断，交叉口和拐角自然形成 */
final class WireLayout {
    /** 失去支撑时让游戏处理掉落。交叉点已固定了两层方向，只有普通线需要重新寻找接头 */
    static BlockState refresh(BlockState state, LevelReader level, BlockPos pos) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.getBlock() instanceof CrossingBlock) {
            return state;
        }
        BlockState updated = connect(state, level, pos);
        if (updated != state && level instanceof ServerLevel) {
            WireNetwork.markAround(level, pos);
        }
        return updated;
    }

    /** 返回当前落点的完整连接状态，不修改世界中的任何方块 */
    static BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            EnumProperty<RedstoneSide> property = RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(side);
            RedstoneSide connection = findSide(level, pos, side);
            state = state.setValue(property, connection);
        }
        return state;
    }

    /** 通知台阶上下的同类线路，拆掉一端时也要让另一端断开 */
    static void notifySteps(BlockState state, LevelAccessor level, BlockPos pos, int flags, int limit) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            Direction back = side.getOpposite();
            WireEvents.notifyWire(state, level, next.above(), back, flags, limit);
            WireEvents.notifyWire(state, level, next.below(), back, flags, limit);
        }
    }

    /** 传输和外观都使用这里找到的线段，避免隔着实心方块供电 */
    static BlockPos wireNeighbor(LevelReader level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        if (!SapphireSignal.loaded(level, next)) {
            return null;
        }
        BlockState neighbor = level.getBlockState(next);
        if (neighbor.getBlock() instanceof CrossingBlock) {
            if (CrossingBlock.bluePort(neighbor, side.getOpposite())) {
                return next;
            }
            return null;
        }
        if (neighbor.getBlock() instanceof SapphireWireBlock) {
            // 接线外观、实际传输和反馈路径共用同一个隔离判定
            if (RegisterLanes.separated(level, pos, next, side)) {
                return null;
            }
            return next;
        }
        // 盖板里的四个端口只接同一高度，不向台阶上或台阶下寻找替代入口
        if (level.getBlockState(pos).getBlock() instanceof CrossingBlock) {
            return null;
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
    private static RedstoneSide findSide(LevelReader level, BlockPos pos, Direction side) {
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
        if (SwitchSignals.connects(neighbor, side.getOpposite()) && !RegisterLanes.separated(level, pos, next, side)) {
            return RedstoneSide.SIDE;
        }
        return RedstoneSide.NONE;
    }
}
