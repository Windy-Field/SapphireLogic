package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.travel.LocalTime;
import dev.sapphirelogic.resonance.tools.travel.ValleyClock;
import net.minecraft.world.level.storage.DerivedLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 旧版附属世界默认借用主世界的时间，只在绑定之后向原版的睡眠与同步逻辑提供本地昼夜 */
@Mixin(DerivedLevelData.class)
abstract class ValleyTimeMixin implements LocalTime {
    @Unique
    private ValleyClock sapphirelogicClock;

    /** 保存当前世界的记录，卸载世界时随同释放 */
    @Override
    public void sapphirelogicBind(ValleyClock clock) {
        sapphirelogicClock = clock;
    }

    /** 原版同步包会把这个时间发送给当前维度中的所有玩家 */
    @Inject(method = "getDayTime", at = @At("HEAD"), cancellable = true)
    private void sapphirelogicRead(CallbackInfoReturnable<Long> result) {
        if (sapphirelogicClock != null) {
            result.setReturnValue(sapphirelogicClock.day());
        }
    }

    /** 只改本维度存档，其他世界继续执行原来的逻辑 */
    @Inject(method = "setDayTime", at = @At("HEAD"), cancellable = true)
    private void sapphirelogicWrite(long value, CallbackInfo callback) {
        if (sapphirelogicClock != null) {
            sapphirelogicClock.set(value);
            callback.cancel();
        }
    }
}
