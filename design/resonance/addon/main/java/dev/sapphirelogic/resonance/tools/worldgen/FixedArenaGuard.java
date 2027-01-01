package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 固定布线的战斗建筑不允许改建，仅由各自的场地决定可以使用的设备 */
abstract class FixedArenaGuard implements ChallengeEdits.Rule {
    private final ArenaKind kind;

    /** 指定本规则负责的场地类型 */
    FixedArenaGuard(ArenaKind kind) {
        this.kind = kind;
    }

    /** 允许设备自身处理通过校验的交互 */
    abstract boolean usable(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, ItemStack stack);

    /** 第二层粉会改变控制信号的去向，场地里不允许叠线 */
    @Override
    public boolean canStack(ServerLevel level, BlockPos pos) {
        return ChallengeSite.find(level, pos, kind) == null;
    }

    /** 生存和创造都不能在场地里拆盖、挖线或打破建筑 */
    @Override
    public boolean beforeBlockBreak(Level world, Player player, BlockPos pos, BlockState state, BlockEntity entity) {
        if (world instanceof ServerLevel level && player instanceof ServerPlayer user) {
            if (ChallengeSite.find(level, pos, kind) != null) {
                return ChallengeEdits.reject(level, user, pos);
            }
        }
        return true;
    }

    /** 点击边界外侧也要看最终落点 */
    @Override
    public boolean canPlace(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState before, BlockState next) {
        if (ChallengeSite.find(level, pos, kind) != null) {
            return ChallengeEdits.reject(level, player, pos);
        }
        return true;
    }

    /** 在物品和方块各自处理右键之前拦住改线、拆盖、剥蜡和放置等操作 */
    @Override
    public InteractionResult inspect(ServerLevel level, ServerPlayer player, BlockHitResult hit, ItemStack stack) {
        BlockPos pos = hit.getBlockPos();
        if (ChallengeSite.find(level, pos, kind) == null) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (usable(level, pos, state, player, stack)) {
            return null;
        }
        // 保留手册、食物和盾牌本身的用法，但不把点击转给建筑里的机关
        if (!stack.isEmpty() && !(stack.getItem() instanceof BlockItem)) {
            return InteractionResult.PASS;
        }
        ChallengeEdits.reject(level, player, pos);
        return InteractionResult.FAIL;
    }

}
