package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.tools.logic.BinaryGate;
import dev.sapphirelogic.tools.logic.GateBlock;
import dev.sapphirelogic.tools.logic.GateModule;
import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 按蓝钮前检查玩家改过的线路。只沿现有导线计数，实际供电交给存储单元和逻辑门 */
final class ForgeLoad {
    private static final List<GatePlan> GATES = GateModule.plans();
    private static final int LAST_WIRE = 19;
    private static final int BRANCH = 12;
    private static final int DELAY = 16;
    private final ServerLevel level;
    private final ForgeArea forge;
    private final Set<BlockPos> wires = new HashSet<>();

    /** 每次按键都重新读取眼前的锻场，不保留上一次的线路数量 */
    ForgeLoad(ServerLevel level, ForgeArea forge) {
        this.level = level;
        this.forge = forge;
    }

    /** 先检查这座机柜到分支的通路，再核对会亮起的近端回路与实际总量 */
    boolean check(int column, BlockPos board, BlockPos socket) {
        Direction front = forge.front();
        var gate = level.getBlockState(socket);
        if (!connectedGate(gate, front)) {
            return false;
        }
        trace(board.relative(front));
        trace(socket.relative(front));
        if (!wires.contains(forge.at(column, -3))) {
            return false;
        }
        if (column == 0) {
            // 中柜点亮两个内侧或门，左右两扇异或门各有一端带电
            for (int side : new int[]{-1, 1}) {
                trace(forge.at(side * BRANCH, -2));
                if (!reachesLamp(side * ForgeArea.TRACK_GAP, 2)) {
                    return false;
                }
            }
        } else {
            // 边柜点亮同侧的两个或门，只有正中的异或门向入口输出
            int side = Integer.signum(column);
            trace(forge.at(side * BRANCH, -2));
            trace(forge.at(side * DELAY, -2));
            if (!reachesLamp(0, 0)) {
                return false;
            }
        }
        var count = forge.count();
        return count != null && inRange(wires.size(), count.total);
    }

    /** 用整数比较四分之一和二分之一，两端都可以取到 */
    static boolean inRange(int active, int total) {
        return total > 0 && active * 4 >= total && active * 2 <= total;
    }

    /** 从装配台的真值表检查替换后的门，两侧都为一时必须能向前送电 */
    private boolean connectedGate(BlockState state, Direction front) {
        if (!(state.getBlock() instanceof GateBlock) || state.getValue(BlockStateProperties.HORIZONTAL_FACING) != front) {
            return false;
        }
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        for (GatePlan plan : GATES) {
            if (plan.result.equals(id.getPath()) && plan.logic instanceof BinaryGate gate) {
                return gate.evaluate(true, true) && !gate.evaluate(true, false) && !gate.evaluate(false, true);
            }
        }
        return false;
    }

    /** 从近端异或门的正面走到入口指示灯旁，玩家可以用自己铺的线绕过缺口 */
    private boolean reachesLamp(int column, int start) {
        trace(forge.at(column, start));
        return wires.contains(forge.at(column, LAST_WIRE));
    }

    /** 检修区只允许平铺，分叉和回环中经过的同一格只算一次 */
    private void trace(BlockPos start) {
        ArrayDeque<BlockPos> pending = new ArrayDeque<>();
        pending.add(start);
        while (!pending.isEmpty()) {
            BlockPos point = pending.removeFirst();
            if (wires.contains(point) || !forge.insideFloor(point)) {
                continue;
            }
            if (!SapphireSignal.loaded(level, point)) {
                continue;
            }
            if (level.getBlockState(point).getBlock() instanceof SapphireWireBlock) {
                wires.add(point);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    pending.addLast(point.relative(side));
                }
            }
        }
    }
}
