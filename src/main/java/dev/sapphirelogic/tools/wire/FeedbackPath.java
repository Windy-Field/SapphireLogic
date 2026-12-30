package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/** 只查同刻竞争的互锁门。沿实际输出线找输入端，不能把位置相近当成接通 */
public final class FeedbackPath {
    /** 返回本门能直接抑制的另一只同类门，多路分叉时由调用方确认是否互相反馈 */
    public static Set<BlockPos> targets(ServerLevel level, BlockPos source, Set<BlockPos> candidates) {
        BlockState state = level.getBlockState(source);
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Set<BlockPos> found = new HashSet<>();
        BlockPos first = source.relative(front);
        if (!SapphireSignal.loaded(level, first)) {
            return found;
        }
        WireChannel entry = WireChannel.enter(first, level.getBlockState(first), front.getOpposite());
        if (entry == null) {
            inspect(level, first, front.getOpposite(), candidates, found);
            return found;
        }
        Set<WireChannel> seen = new HashSet<>();
        ArrayDeque<WireChannel> queue = new ArrayDeque<>();
        queue.add(entry);
        seen.add(entry);
        while (!queue.isEmpty()) {
            WireChannel wire = queue.removeFirst();
            BlockState current = level.getBlockState(wire.pos());
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (!wire.accepts(current, side)) {
                    continue;
                }
                inspect(level, wire.pos().relative(side), side.getOpposite(), candidates, found);
                WireChannel next = wire.next(level, current, side);
                if (next != null && seen.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        found.remove(source);
        return found;
    }

    /** 与非门和或非门只从左右读取，前后两面不能当成反馈输入 */
    private static void inspect(ServerLevel level, BlockPos pos, Direction input,
                                Set<BlockPos> candidates, Set<BlockPos> found) {
        if (!candidates.contains(pos)) {
            return;
        }
        Direction front = level.getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (front.getAxis() != input.getAxis()) {
            found.add(pos);
        }
    }
}
