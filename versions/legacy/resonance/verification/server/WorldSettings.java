package dev.sapphirelogic.resonance.check.mixin;

import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** 原版 GameTest 关闭自然结构。只在这份独立测试模组里打开结构开关，坐标仍由原版按种子计算 */
@Mixin(GameTestServer.class)
abstract class WorldSettings {
    /** 修改构造测试世界时的生成结构选项，保留原版种子和奖励箱配置 */
    @ModifyArg(method = "<clinit>", index = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/WorldOptions;<init>(JZZ)V"))
    private static boolean sapphirelogicGenerateSites(boolean original) {
        return true;
    }
}
