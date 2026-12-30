package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/** 红石上层保留原版的 0 到 15 级强度，相邻两格粉线之间只衰减一级 */
final class CrossingRedstone {
    /** 原版红石粉把交叉点当作邻接设备，向粉线送出时在这里扣掉一级 */
    static int output(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        int power = state.getValue(CrossingBlock.POWER);
        BlockPos neighbor = pos.relative(face);
        if (level instanceof ServerLevel server && !SapphireSignal.loaded(server, neighbor)) {
            return 0;
        }
        if (level.getBlockState(neighbor).is(Blocks.REDSTONE_WIRE)) {
            return Math.max(0, power - 1);
        }
        return power;
    }

    /** 独立更新红石层，只通知它接到的两个端口 */
    static void refresh(ServerLevel level, BlockPos pos, Map<BlockPos, BlockPos> receivers) {
        BlockState state = level.getBlockState(pos);
        int power = 0;
        for (Direction face : Direction.Plane.HORIZONTAL) {
            if (CrossingBlock.redPort(state, face)) {
                power = Math.max(power, input(level, pos, face));
            }
        }
        if (power == state.getValue(CrossingBlock.POWER)) {
            return;
        }
        BlockState next = state.setValue(CrossingBlock.POWER, power);
        level.setBlock(pos, next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (Direction face : Direction.Plane.HORIZONTAL) {
            if (CrossingBlock.redPort(state, face)) {
                receivers.put(pos.relative(face), pos);
            }
        }
    }

    /** 粉末读强度并衰减，拉杆、比较器等设备直接读取朝向本端的输出 */
    private static int input(ServerLevel level, BlockPos pos, Direction face) {
        BlockPos source = pos.relative(face);
        if (!SapphireSignal.loaded(level, source)) {
            return 0;
        }
        BlockState state = level.getBlockState(source);
        if (state.getBlock() instanceof CrossingBlock) {
            if (!CrossingBlock.redPort(state, face.getOpposite())) {
                return 0;
            }
            return Math.max(0, state.getValue(CrossingBlock.POWER) - 1);
        }
        if (state.is(Blocks.REDSTONE_WIRE)) {
            return Math.max(0, state.getValue(CrossingBlock.POWER) - 1);
        }
        if (state.getBlock() instanceof SapphireWireBlock) {
            return 0;
        }
        return level.getSignal(source, face);
    }
}
