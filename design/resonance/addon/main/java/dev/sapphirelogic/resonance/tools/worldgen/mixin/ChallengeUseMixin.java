package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeEdits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/** 在原版执行右键操作时标记玩家，方块实际落地时再查询对应场地 */
@Mixin(ServerPlayerGameMode.class)
abstract class ChallengeUseMixin {
    /** 处理普通方块，以及对着边界外侧放进来的方块 */
    @WrapMethod(method = "useItemOn")
    private InteractionResult sapphirelogicPlace(ServerPlayer player, Level level, ItemStack stack,
                                                InteractionHand hand, BlockHitResult hit,
                                                Operation<InteractionResult> original) {
        if (level instanceof ServerLevel server) {
            InteractionResult blocked = ChallengeEdits.inspect(server, player, hit, stack);
            if (blocked != null) {
                return blocked;
            }
        }
        ServerPlayer previous = ChallengeEdits.begin(player);
        try {
            return original.call(player, level, stack, hand, hit);
        } finally {
            ChallengeEdits.end(previous);
        }
    }

    /** 水桶等物品会自行寻找落点，不经过方块物品的放置方法 */
    @WrapMethod(method = "useItem")
    private InteractionResult sapphirelogicUse(ServerPlayer player, Level level, ItemStack stack,
                                              InteractionHand hand, Operation<InteractionResult> original) {
        ServerPlayer previous = ChallengeEdits.begin(player);
        try {
            return original.call(player, level, stack, hand);
        } finally {
            ChallengeEdits.end(previous);
        }
    }
}
