package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

/** 水轮可以通过同一直线上的轴带动多台机器，反向对顶时整条轴停下 */
public enum Transmission {
    DISCONNECTED("connect", 0),
    IDLE("idle", 0),
    FORWARD("running", 1),
    BACKWARD("running", -1),
    OPPOSED("opposed", 0);

    public static final int REACH = 16;
    private final String status;
    private final int direction;

    /** 同一状态提供转向和提示，机器停转时仍能看出是缺轴、缺动力还是反向对顶 */
    Transmission(String status, int direction) {
        this.status = status;
        this.direction = direction;
    }

    /** 返回传动情况对应的提示名 */
    public String status() {
        return status;
    }

    /** 以同一坐标轴的正向为基准，零表示轴没有转动 */
    public int direction() {
        return direction;
    }

    /** 发电机允许已连接的轴暂时停转，反向对顶则要先调整动力源 */
    public boolean ready() {
        return this != DISCONNECTED && this != OPPOSED;
    }

    /** 轴杆与磨坊的轴孔方向不同，由机壳确定查询方向 */
    public static Transmission at(ServerLevel level, BlockPos pos, BlockState state) {
        AxleBlock block = (AxleBlock) state.getBlock();
        return at(level, pos, block.axis(state));
    }

    /** 分别查找两端的动力源。静止的一端不阻挡另一端带动整根轴 */
    public static Transmission at(ServerLevel level, BlockPos pos, Direction.Axis axis) {
        var forward = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        Transmission first = readEnd(level, pos, forward);
        Transmission second = readEnd(level, pos, forward.getOpposite());
        if (first == DISCONNECTED) {
            return second;
        }
        if (second == DISCONNECTED || second == IDLE) {
            return first;
        }
        if (first == IDLE || first == second) {
            return second;
        }
        return OPPOSED;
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
    private static Transmission readEnd(ServerLevel level, BlockPos origin, Direction side) {
        for (int step = 1; step <= REACH; step = step + 1) {
            BlockPos pos = origin.relative(side, step);
            if (!SapphireSignal.loaded(level, pos)) {
                return DISCONNECTED;
            }
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof AxleBlock block) || block.axis(state) != side.getAxis()) {
                return DISCONNECTED;
            }
            if (block.drives()) {
                int stage = state.getValue(MachineBlock.STAGE);
                if (stage == MachineBlock.FORWARD) {
                    return FORWARD;
                }
                if (stage == MachineBlock.BACKWARD) {
                    return BACKWARD;
                }
                return IDLE;
            }
        }
        return DISCONNECTED;
    }
}
