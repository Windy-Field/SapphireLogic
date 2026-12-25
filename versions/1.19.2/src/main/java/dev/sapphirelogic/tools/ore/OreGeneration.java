package dev.sapphirelogic.tools.ore;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.data.worldgen.features.OreFeatures;
import net.minecraft.data.worldgen.placement.OrePlacements;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import java.util.List;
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
            // 1.19.2 创建内置世界注册表时必须先登记矿脉，再让 Fabric 添加到生物群系
            Holder<ConfiguredFeature<?, ?>> vein = createVein(ore);
            for (OreLayer layer : OreLayer.values()) {
                register(ore, layer, vein);
            }
        }
    }

    /** 从游戏读取原版红石矿的规模，替换为本模组的两种石质 */
    private static Holder<ConfiguredFeature<?, ?>> createVein(DustOreModule ore) {
        BlockState stone = state(ore.stoneOre);
        BlockState deep = state(ore.deepOre);
        int size = OreFeatures.ORE_REDSTONE.value().config().size;
        OreConfiguration config = new OreConfiguration(List.of(
                OreConfiguration.target(OreFeatures.STONE_ORE_REPLACEABLES, stone),
                OreConfiguration.target(OreFeatures.DEEPSLATE_ORE_REPLACEABLES, deep)), size);
        ResourceLocation id = new ResourceLocation(SapphireLogic.MOD_ID, OreLayer.NORMAL.feature(ore.material));
        return BuiltinRegistries.register(BuiltinRegistries.CONFIGURED_FEATURE, id, new ConfiguredFeature<>(Feature.ORE, config));
    }

    /** 从已登记的矿石取得默认状态 */
    private static BlockState state(String path) {
        ResourceLocation id = new ResourceLocation(SapphireLogic.MOD_ID, path);
        return Registry.BLOCK.get(id).defaultBlockState();
    }

    /** 普通层和深层分别匹配对应的红石分布，不改动已有红石生成项 */
    private static void register(DustOreModule ore, OreLayer layer, Holder<ConfiguredFeature<?, ?>> vein) {
        ResourceLocation vanilla = new ResourceLocation(layer.placement("redstone"));
        ResourceLocation id = new ResourceLocation(SapphireLogic.MOD_ID, layer.placement(ore.material));
        PlacedFeature template = OrePlacements.ORE_REDSTONE.value();
        if (layer.lower) {
            template = OrePlacements.ORE_REDSTONE_LOWER.value();
        }
        BuiltinRegistries.register(BuiltinRegistries.PLACED_FEATURE, id, new PlacedFeature(vein, template.placement()));
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registry.PLACED_FEATURE_REGISTRY, id);
        BiomeModifications.addFeature(new RedstoneBiomes(vanilla), GenerationStep.Decoration.UNDERGROUND_ORES, key);
    }

    /** 只选择原本就有这一层红石矿的生物群系 */
    private static final class RedstoneBiomes implements Predicate<BiomeSelectionContext> {
        private final ResourceKey<PlacedFeature> reference;

        /** 将原版放置规则的名称转换为注册键 */
        private RedstoneBiomes(ResourceLocation id) {
            reference = ResourceKey.create(Registry.PLACED_FEATURE_REGISTRY, id);
        }

        /** 交给 Fabric 查询当前生物群系已经启用的矿层 */
        @Override
        public boolean test(BiomeSelectionContext biome) {
            return biome.hasPlacedFeature(reference);
        }
    }
}
