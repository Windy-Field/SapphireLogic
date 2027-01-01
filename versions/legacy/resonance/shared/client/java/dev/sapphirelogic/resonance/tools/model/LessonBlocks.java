package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;

/** 从原版注册表选出手册中标注不同线路的混凝土 */
public final class LessonBlocks {
    /** 旧版用颜色名区分方块编号 */
    public static Block concrete(DyeColor color) {
        String name = color.getName() + "_concrete";
        return BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(name));
    }
}
