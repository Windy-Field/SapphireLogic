package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.arena.ArenaBinding;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 原版手持和发射器都先创建实体、再扣刷怪蛋。在实际位置和体型确定后拒绝越界生成 */
@Mixin(EntityType.class)
abstract class GuardianSpawnMixin {
    /** 让原版拿到空结果，拒绝时不扣数量、不播放生成声音 */
    @Inject(method = "create(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PostSpawnProcessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntitySpawnReason;ZZ)Lnet/minecraft/world/entity/Entity;",
            at = @At("RETURN"), cancellable = true)
    private void sapphirelogicCheckGuardian(CallbackInfoReturnable<Entity> result) {
        Entity entity = result.getReturnValue();
        if (entity != null && entity.level() instanceof ServerLevel level && ArenaBinding.blocked(level, entity)) {
            result.setReturnValue(null);
        }
    }
}
