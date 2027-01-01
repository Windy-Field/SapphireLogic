package dev.sapphirelogic.tools.memory;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;

/** 一次采样只沿接缝走一遍，快照始终按时钟端到复位端排列 */
final class RegisterRow {
    private final Direction front;
    private final Direction right;
    private final Deque<Cell> cells = new ArrayDeque<>();
    private boolean writing;

    /** 用机身朝向确定左右，四个方位共用接线规则 */
    private RegisterRow(Direction front) {
        this.front = front;
        right = front.getClockWise();
    }

    /** 玩家查看时单独读整排，不改变本刻待处理的信号通知 */
    static RegisterRow find(ServerLevel level, BlockPos start) {
        return find(level, start, null);
    }

    /** 从被通知的位置向两端展开，遇到断开的接缝或未加载区块就暂停整排 */
    static RegisterRow find(ServerLevel level, BlockPos start, Set<BlockPos> pending) {
        if (!SapphireSignal.loaded(level, start)) {
            return null;
        }
        BlockState state = level.getBlockState(start);
        if (!(state.getBlock() instanceof MemoryBoard)) {
            return null;
        }
        RegisterRow row = new RegisterRow(state.getValue(MemoryBoard.FRONT));
        Cell origin = new Cell(start.immutable(), state);
        row.cells.add(origin);

        // 一端缺失时仍然标记另一端，避免长排的每一位都从头查找一次
        boolean leftReady = row.extend(level, origin, row.right.getOpposite(), pending);
        boolean rightReady = row.extend(level, origin, row.right, pending);
        if (!leftReady || !rightReady) {
            return null;
        }
        return row;
    }

    /** 汇总已存的各位和当前触点电平，只有玩家实际查看时才生成读数 */
    RegisterReading read(ServerLevel level, BlockPos selected) {
        RegisterReading reading = new RegisterReading(cells.size());
        for (Cell cell : cells) {
            reading.append(cell.previous.getValue(MemoryBoard.OUTPUT), cell.pos.equals(selected));
        }
        reading.inputs(level, selected, front, cells.getFirst().pos, cells.getLast().pos);
        return reading;
    }

    /** 复位优先，时钟到来时若有一根数据线尚未加载，整排保留旧值并记住这次高电平 */
    boolean sample(ServerLevel level, boolean reconnecting) {
        Cell first = cells.getFirst();
        Cell last = cells.getLast();
        Direction left = right.getOpposite();
        if (!SapphireSignal.loaded(level, first.pos.relative(left))) {
            return false;
        }
        boolean clock = SapphireSignal.read(level, first.pos, left);
        boolean resetReady = SapphireSignal.loaded(level, last.pos.relative(right));
        boolean reset = resetReady && SapphireSignal.read(level, last.pos, right);
        boolean rising = clock && !first.previous.getValue(MemoryBoard.CLOCKED);
        boolean canWrite = rising && !reconnecting && resetReady && !reset;
        writing = canWrite && dataReady(level);

        // 没有写入和复位时，数据端的变化不需要重新生成方块状态
        boolean changed = false;
        for (Cell cell : cells) {
            boolean clockChanged = cell.previous.getValue(MemoryBoard.CLOCKED) != clock;
            if (!clockChanged && !reset && !writing) {
                continue;
            }
            cell.next = cell.previous.setValue(MemoryBoard.CLOCKED, clock);
            if (reset) {
                cell.next = cell.next.setValue(MemoryBoard.OUTPUT, false);
            } else if (writing) {
                boolean data = SapphireSignal.read(level, cell.pos, front.getOpposite());
                cell.next = cell.next.setValue(MemoryBoard.OUTPUT, data);
            }
            if (cell.next != cell.previous) {
                changed = true;
            }
        }
        return changed;
    }

    /** 先核对整排，再一次写完所有位，最后才通知输出有变化的下游 */
    void publish(ServerLevel level) {
        if (writing && !dataReady(level)) {
            return;
        }
        for (Cell cell : cells) {
            if (!SapphireSignal.loaded(level, cell.pos) || level.getBlockState(cell.pos) != cell.previous) {
                return;
            }
        }
        for (Cell cell : cells) {
            if (cell.next != cell.previous) {
                level.setBlock(cell.pos, cell.next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        for (Cell cell : cells) {
            boolean before = cell.previous.getValue(MemoryBoard.OUTPUT);
            boolean after = cell.next.getValue(MemoryBoard.OUTPUT);
            if (before != after) {
                level.updateNeighborsAt(cell.pos, cell.previous.getBlock());
            }
        }
    }

    /** 表中任意一位刚接线时，整排都要先对齐时钟 */
    boolean includes(Set<BlockPos> marked) {
        if (marked.isEmpty()) {
            return false;
        }
        for (Cell cell : cells) {
            if (marked.contains(cell.pos)) {
                return true;
            }
        }
        return false;
    }

    /** 只认同向、双方都接通的板子，顺手移除本轮中同一排的其余通知 */
    private boolean extend(ServerLevel level, Cell current, Direction side, Set<BlockPos> pending) {
        var outgoing = MemoryBoard.RIGHT;
        var incoming = MemoryBoard.LEFT;
        boolean toLeft = side != right;
        if (toLeft) {
            outgoing = MemoryBoard.LEFT;
            incoming = MemoryBoard.RIGHT;
        }
        while (current.previous.getValue(outgoing)) {
            BlockPos next = current.pos.relative(side);
            if (!SapphireSignal.loaded(level, next)) {
                return false;
            }
            BlockState state = level.getBlockState(next);
            if (!state.is(current.previous.getBlock()) || state.getValue(MemoryBoard.FRONT) != front) {
                return false;
            }
            if (!state.getValue(incoming)) {
                return false;
            }
            current = new Cell(next, state);
            if (toLeft) {
                cells.addFirst(current);
            } else {
                cells.addLast(current);
            }
            if (pending != null) {
                pending.remove(next);
            }
        }
        return true;
    }

    /** 只在数据端越过区块边界时查询相邻区块，避免把未加载的输入当作零 */
    private boolean dataReady(ServerLevel level) {
        Direction rear = front.getOpposite();
        if (!RegisterClock.crossesBoundary(cells.getFirst().pos, rear)) {
            return true;
        }
        for (Cell cell : cells) {
            if (!SapphireSignal.loaded(level, cell.pos.relative(rear))) {
                return false;
            }
        }
        return true;
    }

    /** 同一位的旧状态和待写状态放在一起，避免在两张表中反复按坐标查找 */
    private static final class Cell {
        private final BlockPos pos;
        private final BlockState previous;
        private BlockState next;

        /** 未发生变化时直接沿用原来的状态 */
        private Cell(BlockPos pos, BlockState state) {
            this.pos = pos;
            previous = state;
            next = state;
        }
    }
}
