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

    /** 空手查看当前值，潜行时按准星所在的左右半边切换拼接 */
    static Component interact(ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockState state = level.getBlockState(pos);
        if (!player.isShiftKeyDown()) {
            var row = RegisterRow.find(level, pos);
            if (row == null) {
                return Component.translatable(PREFIX + "paused");
            }
            int value = 0;
            if (state.getValue(MemoryBoard.OUTPUT)) {
                value = 1;
            }
            return Component.translatable(PREFIX + "value", row.positions().size(), value);
        }
        Direction right = state.getValue(MemoryBoard.FRONT).getClockWise();
        Vec3 offset = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        double towardRight = offset.x * right.getStepX() + offset.z * right.getStepZ();
        BlockPos leftPos = pos;
        if (towardRight < 0) {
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
        if (!(left.getBlock() instanceof MemoryBoard) || !right.is(left.getBlock())) {
            return Component.translatable(PREFIX + "neighbor");
        }
        Direction front = left.getValue(MemoryBoard.FRONT);
        Direction side = front.getClockWise();
        if (right.getValue(MemoryBoard.FRONT) != front || !leftPos.relative(side).equals(rightPos)) {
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
}
