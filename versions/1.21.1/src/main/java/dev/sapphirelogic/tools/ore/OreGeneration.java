package dev.sapphirelogic.tools.ore;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.ServiceLoader;
import java.util.function.Predicate;

/** 跟随原版红石矿的生物群系选择，在同一生成阶段添加独立矿脉 */
public final class OreGeneration {
    /** 新矿物由服务索引自动发现，启动时只登记放置规则 */
    public static void initialize() {
        ClassLoader loader = DustOreModule.class.getClassLoader();
        for (DustOreModule ore : ServiceLoader.load(DustOreModule.class, loader)) {
            for (OreLayer layer : OreLayer.values()) {
                register(ore, layer);
            }
        }
    }

    /** 普通层和深层分别匹配对应的红石分布，不改动已有红石生成项 */
    private static void register(DustOreModule ore, OreLayer layer) {
        ResourceLocation vanilla = ResourceLocation.withDefaultNamespace(layer.placement("redstone"));
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, layer.placement(ore.material));
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, id);
        BiomeModifications.addFeature(new RedstoneBiomes(vanilla), GenerationStep.Decoration.UNDERGROUND_ORES, key);
    }

    /** 只选择原本就有这一层红石矿的生物群系 */
    private static final class RedstoneBiomes implements Predicate<BiomeSelectionContext> {
        private final ResourceKey<PlacedFeature> reference;

        /** 将原版放置规则的名称转换为注册键 */
        private RedstoneBiomes(ResourceLocation id) {
            reference = ResourceKey.create(Registries.PLACED_FEATURE, id);
        }

        /** 交给 Fabric 查询当前生物群系已经启用的矿层 */
        @Override
        public boolean test(BiomeSelectionContext biome) {
            return biome.hasPlacedFeature(reference);
        }
    }
}
