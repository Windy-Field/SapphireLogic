package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** 同一个坐标可能有两根线，遍历时用坐标和层次共同标记一段线路 */
final class WireChannel {
    private final BlockPos pos;
    private final boolean upper;

    /** 固定坐标，避免复用的可移动坐标改变已经放进集合的线路 */
    WireChannel(BlockPos pos, boolean upper) {
        this.pos = pos.immutable();
        this.upper = upper;
    }

    /** 读方块和通知邻居时，使用这段线实际所在的位置 */
    BlockPos pos() {
        return pos;
    }

    /** 只从实际接触的水平面进入。普通粉线仍然走原有的连接规则 */
    static WireChannel enter(BlockPos point, BlockState state, Direction face) {
        if (state.getBlock() instanceof SapphireWireBlock) {
            return new WireChannel(point, false);
        }
        if (state.getBlock() instanceof CrossingBlock && CrossingBlock.bluePort(state, face)) {
            boolean lower = state.getValue(CrossingBlock.LOWER).includes(face);
            return new WireChannel(point, !lower);
        }
        return null;
    }

    /** 普通粉线可接上下方设备，盖板里的线只接分配给本层的两个水平端口 */
    boolean accepts(BlockState state, Direction face) {
        if (!(state.getBlock() instanceof CrossingBlock)) {
            return true;
        }
        boolean bottom = state.getValue(CrossingBlock.LOWER).includes(face);
        return face.getAxis().isHorizontal() && bottom != upper;
    }

    /** 走到下一格后，重新按对方的端口选择上层或下层 */
    WireChannel next(LevelReader level, BlockState state, Direction side) {
        if (!accepts(state, side)) {
            return null;
        }
        BlockPos target = WireLayout.wireNeighbor(level, pos, side);
        if (target == null) {
            return null;
        }
        return enter(target, level.getBlockState(target), side.getOpposite());
    }

    /** 两条线只有坐标和所在层都相同时才是同一段，环路靠这个判断停止重复访问 */
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof WireChannel channel)) {
            return false;
        }
        return upper == channel.upper && pos.equals(channel.pos);
    }

    /** 让同一块盖板上的上下层在访问集合中占据不同位置 */
    @Override
    public int hashCode() {
        return 31 * pos.hashCode() + Boolean.hashCode(upper);
    }

    /** 写回本段电平，保留另一层已经计算好的结果 */
    BlockState power(BlockState state, boolean active) {
        if (!upper) {
            return state.setValue(SapphireWireBlock.POWERED, active);
        }
        int value = 0;
        if (active) {
            value = 15;
        }
        return state.setValue(CrossingBlock.POWER, value);
    }
}
