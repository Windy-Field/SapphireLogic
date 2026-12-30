package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 守住结构的接缝，防止场外活塞推进方块或拉出铜件 */
@Mixin(PistonBaseBlock.class)
abstract class ChallengePistonMixin {
    /** 推动和拉回都要检查原位置及目标位置 */
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private static void sapphirelogicCheckEdge(BlockState state, Level world, BlockPos pos, Direction movement,
                                               boolean destroy, Direction piston, CallbackInfoReturnable<Boolean> result) {
        if (world instanceof ServerLevel level) {
            if (ChallengeSite.protectedAt(level, pos) || ChallengeSite.protectedAt(level, pos.relative(movement))) {
                result.setReturnValue(false);
            }
        }
    }
}
