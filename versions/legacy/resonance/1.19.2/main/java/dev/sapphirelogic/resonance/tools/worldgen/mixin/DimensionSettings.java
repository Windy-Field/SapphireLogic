package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import net.minecraft.core.Registry;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.19.2 缺少向世界预设追加维度的公共入口 */
@Mixin(WorldGenSettings.class)
public interface DimensionSettings {
    /** 服务器开始加载区块前一次性换入包含谐振界的完整维度表 */
    @Mutable
    @Accessor("dimensions")
    void sapphirelogicDimensions(Registry<LevelStem> dimensions);
}
