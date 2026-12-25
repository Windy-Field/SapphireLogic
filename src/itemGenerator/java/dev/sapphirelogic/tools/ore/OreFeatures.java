package dev.sapphirelogic.tools.ore;

import dev.sapphirelogic.tools.JsonFiles;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** 生成 26.4 使用的矿脉和放置规则，矿物之间只共用分布参数 */
public final class OreFeatures {
    private static final int VEIN_SIZE = 8;
    private static final int ICE_HOST_SIZE = 20;
    private static final int NORMAL_ATTEMPTS = 4;
    private static final int LOWER_ATTEMPTS = 8;
    private static final int TOP = 15;
    private static final int LOWER_SPAN = 32;
    private static final int STONE_START = 4;
    private static final int MAX_WORLD_Y = 2031;
    private static final String SPECIAL = "minecraft:height_specific_ore_replaceables";
    private static final String ICE = "minecraft:ice_cave_ore_replaceables";
    private final JsonFiles data;
    private final String namespace;

    /** 所有世界生成数据放入模组自己的命名空间 */
    public OreFeatures(JsonFiles data, String namespace) {
        this.data = data;
        this.namespace = namespace;
    }

    /** 先描述矿脉，再为普通区域和冰洞分别生成两层分布 */
    public void generate(DustOreModule ore) throws IOException {
        Map<String, Object> vein = vein(VEIN_SIZE, namespace + ":" + ore.stoneOre,
                namespace + ":" + ore.deepOre, tag(SPECIAL));
        String folder = namespace + "/worldgen/feature/";
        data.writeDefault(folder + OreLayer.NORMAL.feature(ore.material) + ".json", vein);
        data.writeDefault(folder + OreLayer.ICE_CAVE.feature(ore.material) + ".json", iceCave(vein));
        for (OreLayer layer : OreLayer.values()) {
            writePlacement(ore.material, layer);
        }
    }

    /** 冰洞里先形成石质围岩，再在同一位置生成矿脉 */
    private Map<String, Object> iceCave(Map<String, Object> ore) {
        Map<String, Object> host = rule("any_of", List.of(tag(SPECIAL), tag(ICE)));
        Map<String, Object> rock = vein(ICE_HOST_SIZE, "minecraft:stone", "minecraft:deepslate", host);
        Map<String, Object> first = Map.of("feature", rock, "placement", List.of());
        Map<String, Object> second = Map.of("feature", ore, "placement", List.of());
        return Map.of("type", "minecraft:sequence", "features", List.of(first, second));
    }

    /** 优先匹配普通石头和深板岩，特殊岩层按原版的高度分界选取矿石 */
    private Map<String, Object> vein(int size, String stone, String deep, Map<String, Object> special) {
        Map<String, Object> high = Map.of("predicate_type", "minecraft:height_match",
                "min_inclusive", STONE_START, "max_inclusive", MAX_WORLD_Y);
        Map<String, Object> upperRock = rule("all_of", List.of(high, special));
        List<Map<String, Object>> targets = List.of(
                target(stone, tag("minecraft:stone_ore_replaceables")),
                target(deep, tag("minecraft:deepslate_ore_replaceables")),
                target(stone, upperRock),
                target(deep, special));
        return Map.of("type", "minecraft:ore", "size", size,
                "discard_chance_on_air_exposure", 0.0, "targets", targets);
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

    /** 用方块标签确定哪一类岩石可以被替换 */
    private Map<String, Object> tag(String name) {
        return Map.of("predicate_type", "minecraft:tag_match", "tag", name);
    }

    /** 合并多个条件，例如同时满足高度和石质要求 */
    private Map<String, Object> rule(String type, List<Map<String, Object>> rules) {
        return Map.of("predicate_type", "minecraft:" + type, "rules", rules);
    }

    /** 每个替换条件都对应一个要生成的方块 */
    private Map<String, Object> target(String block, Map<String, Object> condition) {
        return Map.of("state", block, "target", condition);
    }
}
