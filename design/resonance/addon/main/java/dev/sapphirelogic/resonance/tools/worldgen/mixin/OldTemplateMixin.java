package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import dev.sapphirelogic.resonance.tools.worldgen.StructureNames;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** 旧存档可能仍有一部分建筑尚未生成，继续使用原来的拼图坐标 */
@Mixin(StructureTemplateManager.class)
abstract class OldTemplateMixin {
    /** 优先尊重存档和数据包里的自定义模板，仅在旧模板缺失时查找新名称 */
    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private void sapphirelogicFindTemplate(Identifier saved, CallbackInfoReturnable<Optional<StructureTemplate>> result) {
        if (result.getReturnValue().isPresent()) {
            return;
        }
        Identifier current = StructureNames.currentTemplate(saved);
        if (!current.equals(saved)) {
            StructureTemplateManager manager = (StructureTemplateManager) (Object) this;
            result.setReturnValue(manager.get(current));
        }
    }
}
