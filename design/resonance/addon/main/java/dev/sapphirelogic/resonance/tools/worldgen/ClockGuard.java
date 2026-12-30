package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SapphireButton;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 钟庭的控制线路已经接好。玩家只用金座按钮，不必动盖板、复位杆或存储单元 */
public final class ClockGuard implements ChallengeEdits.Rule {
    /** 钟庭独立登记保护范围，不需要在其他场地里判断钟庭的规则 */
    public static void register() {
        ChallengeEdits.add(new ClockGuard());
    }

    /** 第二层粉会改变控制信号的去向，钟庭里不允许叠线 */
    @Override
    public boolean canStack(ServerLevel level, BlockPos pos) {
        return ChallengeSite.clock(level, pos) == null;
    }

    /** 生存和创造都不能在钟庭里拆盖、挖线或打破建筑 */
    @Override
    public boolean beforeBlockBreak(Level world, Player player, BlockPos pos, BlockState state, BlockEntity entity) {
        if (world instanceof ServerLevel level && player instanceof ServerPlayer user) {
            if (ChallengeSite.clock(level, pos) != null) {
                return ChallengeEdits.reject(level, user, pos);
            }
        }
        return true;
    }

    /** 点击边界外侧也要看最终落点 */
    @Override
    public boolean canPlace(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState before, BlockState next) {
        if (ChallengeSite.clock(level, pos) != null) {
            return ChallengeEdits.reject(level, player, pos);
        }
        return true;
    }

    /** 在物品和方块各自处理右键之前拦住改线、拆盖、剥蜡和放置等操作 */
    @Override
    public InteractionResult inspect(ServerLevel level, ServerPlayer player, BlockHitResult hit, ItemStack stack) {
        BlockPos pos = hit.getBlockPos();
        if (ChallengeSite.clock(level, pos) == null) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SapphireButton && level.getBlockState(pos.below()).is(Blocks.GOLD_BLOCK)) {
            if (!player.isShiftKeyDown() || stack.isEmpty()) {
                return null;
            }
        }
        if (stack.isEmpty() && readable(state, player)) {
            return null;
        }
        // 保留手册、食物和盾牌本身的用法，但不把点击转给建筑里的机关
        if (!stack.isEmpty() && !(stack.getItem() instanceof BlockItem)) {
            return InteractionResult.PASS;
        }
        ChallengeEdits.reject(level, player, pos);
        return InteractionResult.FAIL;
    }

    /** 空手查看存储值和潜行查看接线柱读数不会改动接头 */
    private static boolean readable(BlockState state, ServerPlayer player) {
        if (player.isShiftKeyDown()) {
            return state.getBlock() instanceof SignalPost;
        }
        return state.getBlock() instanceof MemoryBoard;
    }
}
