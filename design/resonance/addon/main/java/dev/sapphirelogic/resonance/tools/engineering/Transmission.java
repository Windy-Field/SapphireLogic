package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

/** 水轮可以通过同一直线上的轴带动多台机器，反向对顶时整条轴停下 */
public record Transmission(boolean connected, int direction, boolean opposed) {
    public static final int REACH = 16;
    private static final int MISSING = 2;

    /** 轴杆与磨坊的轴孔方向不同，由机壳确定查询方向 */
    public static Transmission at(ServerLevel level, BlockPos pos, BlockState state) {
        AxleBlock block = (AxleBlock) state.getBlock();
        return at(level, pos, block.axis(state));
    }

    /** 返回传动情况对应的提示名 */
    public String status() {
        if (!connected) {
            return "connect";
        }
        if (opposed) {
            return "opposed";
        }
        if (direction == 0) {
            return "idle";
        }
        return "running";
    }

    /** 从当前机壳向两端查找真实水轮，不以其他轴杆的旧转速作为动力 */
    public static Transmission at(ServerLevel level, BlockPos pos, Direction.Axis axis) {
        var forward = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        int first = readEnd(level, pos, forward);
        int second = readEnd(level, pos, forward.getOpposite());
        if (first == MISSING && second == MISSING) {
            return new Transmission(false, 0, false);
        }
        if (first == MISSING || first == 0) {
            if (second == MISSING) {
                return new Transmission(true, 0, false);
            }
            return new Transmission(true, second, false);
        }
        if (second != MISSING && second != 0 && first != second) {
            return new Transmission(true, 0, true);
        }
        return new Transmission(true, first, false);
    }

    /** 水轮启停或轴被拆下，只通知同轴且已经加载的机器 */
    public static void changed(ServerLevel level, BlockPos origin, Direction.Axis axis) {
        visit(level, origin, axis, MachineEntity::invalidate);
    }

    /** 两端都沿直轴查找，遇到另一个动力源时停止，不把两段传动混在一起 */
    public static void visit(ServerLevel level, BlockPos origin, Direction.Axis axis, Consumer<MachineEntity> action) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side.getAxis() != axis) {
                continue;
            }
            for (int step = 1; step <= REACH; step = step + 1) {
                BlockPos pos = origin.relative(side, step);
                if (!SapphireSignal.loaded(level, pos)) {
                    break;
                }
                BlockState state = level.getBlockState(pos);
                if (!(state.getBlock() instanceof AxleBlock block) || block.axis(state) != axis) {
                    break;
                }
                if (level.getBlockEntity(pos) instanceof MachineEntity unit) {
                    action.accept(unit);
                }
                if (block.drives()) {
                    break;
                }
            }
        }
    }

    /** 遇到空隙、直角、未加载区块立即停止，不申请新的区块票 */
    private static int readEnd(ServerLevel level, BlockPos origin, Direction side) {
        for (int step = 1; step <= REACH; step = step + 1) {
            BlockPos pos = origin.relative(side, step);
            if (!SapphireSignal.loaded(level, pos)) {
                return MISSING;
            }
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof AxleBlock block) || block.axis(state) != side.getAxis()) {
                return MISSING;
            }
            if (block.drives()) {
                int stage = state.getValue(MachineBlock.STAGE);
                if (stage == MachineBlock.FORWARD) {
                    return 1;
                }
                if (stage == MachineBlock.BACKWARD) {
                    return -1;
                }
                return 0;
            }
        }
        return MISSING;
    }
}
