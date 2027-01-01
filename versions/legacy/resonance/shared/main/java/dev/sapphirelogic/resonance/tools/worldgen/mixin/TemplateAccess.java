package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import com.mojang.datafixers.util.Either;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 较早的拼图元素没有公开模板编号，锻场需要读取它来选择实际的线路图 */
@Mixin(SinglePoolElement.class)
public interface TemplateAccess {
    /** 命名模板返回左侧编号，临时模板返回右侧结构本身 */
    @Accessor("template")
    Either<ResourceLocation, StructureTemplate> sapphirelogicTemplate();
}
