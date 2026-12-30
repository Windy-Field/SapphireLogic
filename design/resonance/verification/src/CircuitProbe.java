package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.logic.GateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** 只读检查已经稳定的主板，定位跨区块断点、未刷新的输出和输入不符的逻辑门 */
public final class CircuitProbe {
    private final ServerLevel level;
    private int mistakes;

    /** 检查代码放在测试模组中，不会在玩家的游戏中扫描区块 */
    public CircuitProbe(ServerLevel level) {
        this.level = level;
    }

    /** 接收全部到位后，门的实际状态应与输入计算的状态一致 */
    public void gate(BlockPos pos, BlockState state, GateBlock gate) {
        if (gate.sample(level, pos, state) != state) {
            report("gate", pos, state);
        }
    }

    /** 直接相连的两格粉应同时通电，电源旁的第一格也必须有电 */
    public void wire(BlockPos pos, BlockState state) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = WireLayout.wireNeighbor(level, pos, side);
            if (neighbor != null) {
                boolean powered = power(state, side);
                boolean next = power(level.getBlockState(neighbor), side.getOpposite());
                if (powered != next) {
                    report("split " + neighbor, pos, state);
                }
            }
        }
        if (!(state.getBlock() instanceof CrossingBlock) && !state.getValue(SapphireWireBlock.POWERED)) {
            for (Direction side : Direction.values()) {
                BlockPos source = pos.relative(side);
                if (SwitchSignals.suppliesWire(level, source, side)) {
                    report("source " + source, pos, state);
                }
            }
        }
    }

    /** 交叉点的两层可能亮灭不同，探针只比较相向的接头 */
    private boolean power(BlockState state, Direction face) {
        if (state.getBlock() instanceof CrossingBlock) {
            return CrossingBlock.bluePower(state, face);
        }
        return state.getValue(SapphireWireBlock.POWERED);
    }

    /** 限制错误明细数量，保留完整的总数 */
    private void report(String issue, BlockPos pos, BlockState state) {
        if (mistakes < 12) {
            System.out.println("COURT UNSTABLE " + issue + " " + pos + " " + state);
        }
        mistakes = mistakes + 1;
    }

    /** 将启动时的断点也计入验收结果 */
    public int mistakes() {
        return mistakes;
    }
}
