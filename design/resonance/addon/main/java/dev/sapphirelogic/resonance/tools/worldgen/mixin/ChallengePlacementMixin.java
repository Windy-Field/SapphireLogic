package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.worldgen.ChallengeEdits;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 只在服务端写入之前检查落点，放置失败时原版不会消耗物品 */
@Mixin(Level.class)
abstract class ChallengePlacementMixin {
    /** 方块类型和允许数量由落点所属的场地决定 */
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void sapphirelogicPlacement(BlockPos pos, BlockState next, int flags, int depth,
                                        CallbackInfoReturnable<Boolean> result) {
        Object world = this;
        if (world instanceof ServerLevel level && !ChallengeEdits.allow(level, pos, next)) {
            result.setReturnValue(false);
        }
    }
}
