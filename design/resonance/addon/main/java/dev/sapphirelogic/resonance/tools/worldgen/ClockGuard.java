package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SapphireButton;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 钟庭只开放金座按钮和原有的状态查看操作 */
public final class ClockGuard extends FixedArenaGuard {
    /** 场内线路沿用固定接线保护 */
    private ClockGuard() {
        super(ArenaKind.CLOCK);
    }

    /** 注册一次钟庭规则 */
    public static void register() {
        ChallengeEdits.add(new ClockGuard());
    }

    /** 按金座按钮、空手看存储值或潜行看接线柱都不会改动原有布线 */
    @Override
    boolean usable(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, ItemStack stack) {
        if (state.getBlock() instanceof SapphireButton && level.getBlockState(pos.below()).is(Blocks.GOLD_BLOCK)) {
            return !player.isShiftKeyDown() || stack.isEmpty();
        }
        if (!stack.isEmpty()) {
            return false;
        }
        if (player.isShiftKeyDown()) {
            return state.getBlock() instanceof SignalPost;
        }
        return state.getBlock() instanceof MemoryBoard;
    }
}
