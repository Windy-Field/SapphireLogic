package dev.sapphirelogic.resonance.tools.hud.mixin;

import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 保留原版血量动画和紫色边框，只在守卫自己的血条上加分隔线 */
@Mixin(BossHealthOverlay.class)
abstract class GuardianBarMixin {
    private static final int SAPPHIRE_DIVIDER = 0xD0080012;
    @Shadow @Final private static int BAR_WIDTH;
    @Shadow @Final private static int BAR_HEIGHT;

    /** 背景和进度都画完后再加刻线，名字、语言和同时显示的其他血条都不参与判断 */
    @Inject(method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",
            at = @At("TAIL"))
    private void sapphirelogicDividers(GuiGraphicsExtractor graphics, int left, int top, BossEvent bar,
                                       CallbackInfo callback) {
        var level = Minecraft.getInstance().level;
        if (level == null || bar.getOverlay() != BossEvent.BossBarOverlay.PROGRESS) {
            return;
        }
        if (!(level.getEntity(bar.getId()) instanceof ArenaGuardian guardian)) {
            return;
        }
        int count = guardian.healthSegments();
        for (int step = 1; step < count; step = step + 1) {
            // 使用原版计算进度末端的取整方法，血量恰好到达阈值时与刻线对齐
            float fraction = (float) step / count;
            int x = left + Mth.lerpDiscrete(fraction, 0, BAR_WIDTH);
            graphics.fill(x, top + 1, x + 1, top + BAR_HEIGHT - 1, SAPPHIRE_DIVIDER);
        }
    }
}
