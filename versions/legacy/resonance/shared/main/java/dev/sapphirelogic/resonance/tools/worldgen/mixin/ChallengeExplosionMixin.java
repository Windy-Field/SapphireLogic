package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 爆炸对生物仍有效，结算方块掉落前只剔除挑战建筑内部的位置 */
@Mixin(Explosion.class)
abstract class ChallengeExplosionMixin {
    @Shadow
    @Final
    private Level level;

    /** 旧版将待破坏的方块保存在爆炸对象中，原地删除可以同时修正客户端收到的清单 */
    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void sapphirelogicProtectArena(boolean particles, CallbackInfo callback) {
        if (!(level instanceof ServerLevel server) || level.dimension() != Passage.VALLEY) {
            return;
        }
        var explosion = (Explosion) (Object) this;
        var positions = explosion.getToBlow().iterator();
        while (positions.hasNext()) {
            if (ChallengeSite.protectedAt(server, positions.next())) {
                positions.remove();
            }
        }
    }
}
