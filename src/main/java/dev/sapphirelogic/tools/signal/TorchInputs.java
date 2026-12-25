package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 蓝晶火把只看支撑面上的蓝晶输入，不把普通方块变成红石电源 */
public final class TorchInputs {
    private static final int DELAY = 2;

    /** 支撑方块本身可以是蓝宝石块，也可以由它旁边的蓝晶线路控制 */
    static boolean powered(Level level, BlockPos pos, Direction back) {
        BlockPos support = pos.relative(back);
        if (!SapphireSignal.loaded(level, support)) {
            return false;
        }
        if (SapphireSignal.read(level, pos, back)) {
            return true;
        }
        if (!level.getBlockState(support).isRedstoneConductor(level, support)) {
            return false;
        }
        for (Direction side : Direction.values()) {
            if (side != back.getOpposite() && SapphireSignal.read(level, support, side)) {
                return true;
            }
        }
        return false;
    }

    /** 只有蓝晶源或粉线变化时才检查它们周围的支撑面，避免每刻扫描地图 */
    public static void changed(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        if (!isCircuit(before) && !isCircuit(after)) {
            return;
        }
        for (Direction side : Direction.values()) {
            BlockPos support = pos.relative(side);
            if (!SapphireSignal.loaded(level, support)) {
                continue;
            }
            if (level.getBlockState(support).isRedstoneConductor(level, support)) {
                notifyAttached(level, support, side.getOpposite());
            }
        }
    }

    /** 只给安装在当前支撑面上的火把安排更新，避免误触发旁边另一面墙的火把 */
    private static void notifyAttached(ServerLevel level, BlockPos support, Direction input) {
        for (Direction side : Direction.values()) {
            if (side == input || side == Direction.DOWN) {
                continue;
            }
            BlockPos target = support.relative(side);
            if (!SapphireSignal.loaded(level, target)) {
                continue;
            }
            BlockState torch = level.getBlockState(target);
            if (torch.getBlock() instanceof SapphireTorch && SapphireTorch.supportSide(torch) == side.getOpposite()) {
                level.scheduleTick(target, torch.getBlock(), DELAY);
            }
        }
    }

    /** 两种安装方式共用同一条蓝晶输入规则 */
    private static boolean isCircuit(BlockState state) {
        return state.getBlock() instanceof SapphireWireBlock || state.getBlock() instanceof WirePort;
    }
}
