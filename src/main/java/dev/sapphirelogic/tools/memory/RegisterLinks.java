package dev.sapphirelogic.tools.memory;

import dev.sapphirelogic.tools.signal.SignalClock;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 玩家从接缝任一边操作都只改变这一对板子的连接，不影响其他接缝 */
public final class RegisterLinks {
    private static final String PREFIX = "sapphirelogic.memory.";
    private static final double CENTER = 0.125;

    /** 空手查看整排数据，潜行时才会调整接缝 */
    static Component interact(ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            RegisterRow row = RegisterRow.find(level, pos);
            if (row == null) {
                return Component.translatable(PREFIX + "paused");
            }
            RegisterReading reading = row.read(level, pos);
            reading.checkProgress(player);
            return reading.message();
        }
        return chooseSeam(level, pos, player, hit);
    }

    /** 点在中央时只有一条可选接缝才自动选边，避免误拆另一侧 */
    private static Component chooseSeam(ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockState state = level.getBlockState(pos);
        Direction right = state.getValue(MemoryBoard.FRONT).getClockWise();
        Vec3 offset = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        double towardRight = offset.x * right.getStepX() + offset.z * right.getStepZ();
        boolean chooseLeft = towardRight < 0;
        if (Math.abs(towardRight) <= CENTER) {
            BlockPos leftNeighbor = pos.relative(right.getOpposite());
            BlockPos rightNeighbor = pos.relative(right);
            if (!SapphireSignal.loaded(level, leftNeighbor) || !SapphireSignal.loaded(level, rightNeighbor)) {
                return Component.translatable(PREFIX + "paused");
            }
            boolean leftReady = aligned(state, level.getBlockState(leftNeighbor));
            boolean rightReady = aligned(state, level.getBlockState(rightNeighbor));
            if (leftReady && rightReady) {
                return Component.translatable(PREFIX + "choose");
            }
            if (!leftReady && !rightReady) {
                return Component.translatable(PREFIX + "neighbor");
            }
            chooseLeft = leftReady;
        }
        BlockPos leftPos = pos;
        if (chooseLeft) {
            leftPos = pos.relative(right.getOpposite());
        }
        BlockPos rightPos = leftPos.relative(right);
        if (!player.mayBuild() || !level.mayInteract(player, leftPos) || !level.mayInteract(player, rightPos)) {
            return Component.translatable(PREFIX + "protected");
        }
        return toggle(level, leftPos, rightPos);
    }

    /** 只允许水平方向相邻、朝向相同的两块板拼接 */
    public static Component toggle(ServerLevel level, BlockPos leftPos, BlockPos rightPos) {
        if (!SapphireSignal.loaded(level, leftPos) || !SapphireSignal.loaded(level, rightPos)) {
            return Component.translatable(PREFIX + "paused");
        }
        BlockState left = level.getBlockState(leftPos);
        BlockState right = level.getBlockState(rightPos);
        if (!(left.getBlock() instanceof MemoryBoard) || !aligned(left, right)) {
            return Component.translatable(PREFIX + "neighbor");
        }
        Direction front = left.getValue(MemoryBoard.FRONT);
        Direction side = front.getClockWise();
        if (!leftPos.relative(side).equals(rightPos)) {
            return Component.translatable(PREFIX + "neighbor");
        }
        boolean joined = left.getValue(MemoryBoard.RIGHT) && right.getValue(MemoryBoard.LEFT);

        // 只有两个标记同时存在才算接通，避免单边留下的接头意外接入新板
        level.setBlockAndUpdate(leftPos, left.setValue(MemoryBoard.RIGHT, !joined));
        level.setBlockAndUpdate(rightPos, right.setValue(MemoryBoard.LEFT, !joined));
        RegisterClock clock = SignalClock.registers(level);
        clock.reconnect(leftPos);
        clock.reconnect(rightPos);
        if (joined) {
            return Component.translatable(PREFIX + "split");
        }
        return Component.translatable(PREFIX + "joined");
    }

    /** 不同朝向的存储单元即使贴在一起也要保持独立 */
    private static boolean aligned(BlockState cell, BlockState neighbor) {
        return neighbor.is(cell.getBlock()) && neighbor.getValue(MemoryBoard.FRONT) == cell.getValue(MemoryBoard.FRONT);
    }
}
