package dev.sapphirelogic.resonance.tools.hud.mixin;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 旧版模型把面片保存在私有数组中，烘焙水轮时需要调整木板两端的位置 */
@Mixin(ModelPart.Cube.class)
public interface WheelFaces {
    /** 只在模型构造时读取一次，运行中不改顶点 */
    @Accessor("polygons")
    ModelPart.Polygon[] sapphirelogicFaces();
}
