package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.arena.ArenaBinding;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 拦截命令、跨维度传送和其他模组直接加入的守卫，原版读档走独立的区块加载流程 */
@Mixin(ServerLevel.class)
abstract class GuardianJoinMixin {
    /** 在真正加入之前校验碰撞箱，保护范围按实体落点而非操作者位置判定 */
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void sapphirelogicAdmitGuardian(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (!ArenaBinding.admit((ServerLevel) (Object) this, entity)) {
            result.setReturnValue(false);
        }
    }

    /** 命令按返回值报告生成是否成功，避免拦住了实体却向管理员报告成功 */
    @Inject(method = "tryAddFreshEntityWithPassengers", at = @At("HEAD"), cancellable = true)
    private void sapphirelogicCheckSummon(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (ArenaBinding.blocked((ServerLevel) (Object) this, entity)) {
            result.setReturnValue(false);
        }
    }
}
