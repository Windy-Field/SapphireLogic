package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** 爆炸照常影响生物，只从破坏列表中移除挑战区内部的方块 */
@Mixin(ServerExplosion.class)
abstract class ChallengeExplosionMixin {
    /** 在计算掉落和点火之前排除受保护的位置，避免只保住方块却额外掉出材料 */
    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"), cancellable = true)
    private void sapphirelogicProtectArena(CallbackInfoReturnable<List<BlockPos>> result) {
        var explosion = (ServerExplosion) (Object) this;
        var level = explosion.level();
        if (level.dimension() != Passage.VALLEY) {
            return;
        }
        List<BlockPos> outside = new ArrayList<>();
        for (BlockPos pos : result.getReturnValue()) {
            if (!ChallengeSite.protectedAt(level, pos)) {
                outside.add(pos);
            }
        }
        result.setReturnValue(outside);
    }
}
