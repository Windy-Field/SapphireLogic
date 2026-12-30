package dev.sapphirelogic.tools.memory;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** 一排同向存储单元的快照，只有控制信号由两端共享 */
final class RegisterRow {
    private final Direction front;
    private final Direction right;
    private final Map<BlockPos, BlockState> cells = new LinkedHashMap<>();
    private final Map<BlockPos, BlockState> changes = new LinkedHashMap<>();
    private BlockPos first;
    private BlockPos last;

    /** 用机身朝向确定左右，四个方位共用接线规则 */
    private RegisterRow(Direction front) {
        this.front = front;
        right = front.getClockWise();
    }

    /** 仅沿双方都确认的接缝移动，接缝跨入未加载区块时整排暂停 */
    static RegisterRow find(ServerLevel level, BlockPos start) {
        BlockState state = level.getBlockState(start);
        RegisterRow row = new RegisterRow(state.getValue(MemoryBoard.FRONT));
        BlockPos pos = start.immutable();
        while (state.getValue(MemoryBoard.LEFT)) {
            pos = pos.relative(row.right.getOpposite());
            if (!row.compatible(level, pos)) {
                return null;
            }
            state = level.getBlockState(pos);
            if (!state.getValue(MemoryBoard.RIGHT)) {
                return null;
            }
        }
        row.first = pos;
        while (true) {
            row.cells.put(pos, state);
            if (!state.getValue(MemoryBoard.RIGHT)) {
                row.last = pos;
                return row;
            }
            pos = pos.relative(row.right);
            if (!row.compatible(level, pos)) {
                return null;
            }
            state = level.getBlockState(pos);
            if (!state.getValue(MemoryBoard.LEFT)) {
                return null;
            }
        }
    }

    /** 时钟只读左端，复位只读右端，时钟持续为高时不重复写入 */
    boolean sample(ServerLevel level, boolean reconnecting) {
        Direction left = right.getOpposite();
        if (!SapphireSignal.loaded(level, first.relative(left)) || !SapphireSignal.loaded(level, last.relative(right))) {
            return false;
        }
        boolean clock = SapphireSignal.read(level, first, left);
        boolean reset = SapphireSignal.read(level, last, right);
        boolean rising = clock && !cells.get(first).getValue(MemoryBoard.CLOCKED);
        boolean write = rising && !reconnecting && !reset;
        Direction rear = front.getOpposite();
        for (BlockPos pos : cells.keySet()) {
            BlockState previous = cells.get(pos);
            BlockState next = previous.setValue(MemoryBoard.CLOCKED, clock);
            if (reset) {
                next = next.setValue(MemoryBoard.OUTPUT, false);
            } else if (write) {
                // 每一位只看自己的后端，绝不从另一位借用数据
                boolean data = SapphireSignal.read(level, pos, rear);
                next = next.setValue(MemoryBoard.OUTPUT, data);
            }
            if (next != previous) {
                changes.put(pos, next);
            }
        }
        return !changes.isEmpty();
    }

    /** 先核对整排仍然完整，再一次写完所有位，最后才通知下游 */
    void publish(ServerLevel level) {
        for (BlockPos pos : cells.keySet()) {
            if (!SapphireSignal.loaded(level, pos) || level.getBlockState(pos) != cells.get(pos)) {
                return;
            }
        }
        for (BlockPos pos : changes.keySet()) {
            level.setBlock(pos, changes.get(pos), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        for (BlockPos pos : changes.keySet()) {
            boolean before = cells.get(pos).getValue(MemoryBoard.OUTPUT);
            boolean after = changes.get(pos).getValue(MemoryBoard.OUTPUT);
            if (before != after) {
                level.updateNeighborsAt(pos, cells.get(pos).getBlock());
            }
        }
    }

    /** 供时钟去重，同一行没有全局编号，拆开以后自动成为两行 */
    Set<BlockPos> positions() {
        return cells.keySet();
    }

    /** 表中任意一位刚接线时，整排都要先对齐时钟 */
    boolean includes(Set<BlockPos> marked) {
        if (marked.isEmpty()) {
            return false;
        }
        for (BlockPos pos : cells.keySet()) {
            if (marked.contains(pos)) {
                return true;
            }
        }
        return false;
    }

    /** 不读取远处未加载的方块，也不接入反向或垂直的板子 */
    private boolean compatible(ServerLevel level, BlockPos pos) {
        if (!SapphireSignal.loaded(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof MemoryBoard && state.getValue(MemoryBoard.FRONT) == front;
    }
}
