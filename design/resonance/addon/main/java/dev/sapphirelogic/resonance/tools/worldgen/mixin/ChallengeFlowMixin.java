package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 从场外倒水也不能冲掉挑战区的控制线 */
@Mixin(FlowingFluid.class)
abstract class ChallengeFlowMixin {
    /** 在原版先掉落粉末再放入水的步骤之前检查流向 */
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void sapphirelogicKeepArenaDry(LevelAccessor world, BlockPos pos, BlockState state, Direction side,
                                          FluidState fluid, CallbackInfo callback) {
        if (world instanceof ServerLevel level && ChallengeSite.protectedAt(level, pos)) {
            callback.cancel();
        }
    }
}
