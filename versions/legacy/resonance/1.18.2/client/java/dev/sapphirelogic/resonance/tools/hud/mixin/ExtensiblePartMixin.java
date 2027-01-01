package dev.sapphirelogic.resonance.tools.hud.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sapphirelogic.resonance.tools.model.ExtensiblePart;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 补足旧版没有的模型缩放字段，普通关节保持原尺寸 */
@Mixin(ModelPart.class)
abstract class ExtensiblePartMixin implements ExtensiblePart {
    @Unique
    private float sapphirelogicHeight = 1;
    @Unique
    private float sapphirelogicLength = 1;

    /** 更新当前帧的伸缩长度 */
    @Override
    public void sapphirelogicStretch(float height, float length) {
        sapphirelogicHeight = height;
        sapphirelogicLength = length;
    }

    /** 在当前部件平移和旋转完成后才缩放，吊架基点不会跟着缆绳移动 */
    @Inject(method = "translateAndRotate", at = @At("RETURN"))
    private void sapphirelogicTransform(PoseStack pose, CallbackInfo callback) {
        if (sapphirelogicHeight != 1 || sapphirelogicLength != 1) {
            pose.scale(1, sapphirelogicHeight, sapphirelogicLength);
        }
    }
}
