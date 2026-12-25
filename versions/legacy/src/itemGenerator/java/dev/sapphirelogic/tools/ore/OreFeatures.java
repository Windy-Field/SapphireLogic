package dev.sapphirelogic.tools.ore;

import dev.sapphirelogic.tools.JsonFiles;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** 生成旧版使用的矿脉和放置规则，矿物之间只共用分布参数 */
public final class OreFeatures {
    private static final int VEIN_SIZE = 8;
    private static final int NORMAL_ATTEMPTS = 4;
    private static final int LOWER_ATTEMPTS = 8;
    private static final int TOP = 15;
    private static final int LOWER_SPAN = 32;
    private final JsonFiles data;
    private final String namespace;

    /** 所有世界生成数据放入模组自己的命名空间 */
    public OreFeatures(JsonFiles data, String namespace) {
        this.data = data;
        this.namespace = namespace;
    }

    /** 两种岩石共用同一矿脉，放置时再根据原有方块选择矿石 */
    public void generate(DustOreModule ore) throws IOException {
        List<Map<String, Object>> targets = List.of(
                target(ore.stoneOre, "minecraft:stone_ore_replaceables"),
                target(ore.deepOre, "minecraft:deepslate_ore_replaceables"));
        Map<String, Object> config = Map.of("size", VEIN_SIZE,
                "discard_chance_on_air_exposure", 0.0, "targets", targets);
        String folder = namespace + "/worldgen/configured_feature/";
        String path = folder + OreLayer.NORMAL.feature(ore.material) + ".json";
        data.writeDefault(path, Map.of("type", "minecraft:ore", "config", config));
        for (OreLayer layer : OreLayer.values()) {
            writePlacement(ore.material, layer);
        }
    }

    /** 旧版数据包用方块名和初始属性描述替换结果 */
    private Map<String, Object> target(String ore, String tag) {
        Map<String, String> test = Map.of("predicate_type", "minecraft:tag_match", "tag", tag);
        Map<String, Object> state = Map.of("Name", namespace + ":" + ore, "Properties", Map.of("lit", "false"));
        return Map.of("state", state, "target", test);
    }

    /** 第一层从世界底部到 Y=15 均匀取样，第二层的峰值在世界底部 */
    private void writePlacement(String material, OreLayer layer) throws IOException {
        int count = NORMAL_ATTEMPTS;
        Map<String, Object> height = Map.of("type", "minecraft:uniform",
                "min_inclusive", Map.of("above_bottom", 0), "max_inclusive", Map.of("absolute", TOP));
        if (layer.lower) {
            count = LOWER_ATTEMPTS;
            height = Map.of("type", "minecraft:trapezoid",
                    "min_inclusive", Map.of("above_bottom", -LOWER_SPAN),
                    "max_inclusive", Map.of("above_bottom", LOWER_SPAN));
        }
        List<Map<String, Object>> steps = List.of(
                Map.of("type", "minecraft:count", "count", count),
                Map.of("type", "minecraft:in_square"),
                Map.of("type", "minecraft:height_range", "height", height),
                Map.of("type", "minecraft:biome"));
        String feature = namespace + ":" + layer.feature(material);
        String path = namespace + "/worldgen/placed_feature/" + layer.placement(material) + ".json";
        data.writeDefault(path, Map.of("feature", feature, "placement", steps));
    }
}
