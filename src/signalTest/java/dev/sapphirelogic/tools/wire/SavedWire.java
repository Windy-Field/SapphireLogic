package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

import java.util.Map;

/** 在独立测试世界重现旧版保存的灯光和线头，走与区块加载相同的检查入口 */
public final class SavedWire {
    /** 只改保存的方块状态，不发送普通邻居通知，以免掩盖读档问题 */
    public static void restore(ServerLevel level, BlockPos wire, Direction side) {
        var sides = Map.of(Direction.NORTH, BlockStateProperties.NORTH_REDSTONE,
                Direction.EAST, BlockStateProperties.EAST_REDSTONE,
                Direction.SOUTH, BlockStateProperties.SOUTH_REDSTONE,
                Direction.WEST, BlockStateProperties.WEST_REDSTONE);
        BlockPos lamp = wire.relative(side);
        var lit = level.getBlockState(lamp).setValue(BlockStateProperties.LIT, true);
        var connected = level.getBlockState(wire).setValue(sides.get(side), RedstoneSide.SIDE);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(lamp, lit, flags);
        level.setBlock(wire, connected, flags);
        WireRecovery.remember(level, wire);
    }
}
