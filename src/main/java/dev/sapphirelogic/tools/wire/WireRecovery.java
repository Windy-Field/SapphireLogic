package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 旧存档可能保存了伸向红石器械的蓝晶线和被它点亮的红石灯 */
final class WireRecovery {
    private static final Map<ServerLevel, Set<BlockPos>> pending = new WeakHashMap<>();

    /** 区块加载时只记录线的位置，等这一轮加载完成后再访问相邻的方块 */
    static void remember(ServerLevel level, BlockPos pos) {
        Set<BlockPos> wires = pending.get(level);
        if (wires == null) {
            wires = new HashSet<>();
            pending.put(level, wires);
        }
        wires.add(pos.immutable());
    }

    /** 每批记录只用一次，已经卸载的区块留到下次加载时再处理 */
    static void refresh(ServerLevel level) {
        Set<BlockPos> wires = pending.remove(level);
        if (wires == null) {
            return;
        }
        for (BlockPos pos : wires) {
            if (SapphireSignal.loaded(level, pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof SapphireWireBlock) {
                    checkNeighbors(level, pos, state);
                }
            }
        }
    }

    /** 只重新检查紧邻蓝晶线的红石器械，灯的余亮和真正的红石供电交给原版处理 */
    private static void checkNeighbors(ServerLevel level, BlockPos pos, BlockState wire) {
        boolean checkShape = false;
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            if (!SapphireSignal.loaded(level, neighbor)) {
                continue;
            }
            BlockState state = level.getBlockState(neighbor);
            if (!SwitchSignals.redstoneDevice(state)) {
                continue;
            }
            if (side.getAxis().isHorizontal()) {
                checkShape = true;
            }
            if (state.is(Blocks.REDSTONE_LAMP) && state.getValue(BlockStateProperties.LIT)) {
                WireEvents.notifyReceiver(level, neighbor, pos);
            }
        }
        if (checkShape) {
            BlockState corrected = WireLayout.connect(wire, level, pos);
            if (corrected != wire) {
                level.setBlock(pos, corrected, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }
}
