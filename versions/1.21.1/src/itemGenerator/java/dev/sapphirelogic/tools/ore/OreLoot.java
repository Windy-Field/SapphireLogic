package dev.sapphirelogic.tools.ore;

import java.util.List;
import java.util.Map;

/** 精准采集时保留矿石，正常挖掘时掉一颗宝石，时运按原版钻石矿计算 */
public final class OreLoot {
    /** 精准采集优先，只有掉落宝石时才应用时运和爆炸衰减 */
    public static Map<String, Object> table(String block, String gemId) {
        Map<String, Object> silk = Map.of("type", "minecraft:item", "name", block,
                "conditions", List.of(silkTouch()));
        Map<String, Object> gem = Map.of("type", "minecraft:item", "name", gemId,
                "functions", List.of(fortune(), Map.of("function", "minecraft:explosion_decay")));
        Map<String, Object> choice = Map.of("type", "minecraft:alternatives", "children", List.of(silk, gem));
        Map<String, Object> pool = Map.of("rolls", 1, "bonus_rolls", 0, "entries", List.of(choice));
        return Map.of("type", "minecraft:block", "pools", List.of(pool));
    }

    /** 用原版工具谓词检查精准采集附魔 */
    private static Map<String, Object> silkTouch() {
        Map<String, Object> enchantment = Map.of("enchantments", "minecraft:silk_touch", "levels", Map.of("min", 1));
        Map<String, Object> predicates = Map.of("minecraft:enchantments", List.of(enchantment));
        return Map.of("condition", "minecraft:match_tool", "predicate", Map.of("predicates", predicates));
    }

    /** 直接交给游戏计算宝石数量，避免各版本各自维护时运概率 */
    private static Map<String, Object> fortune() {
        return Map.of("function", "minecraft:apply_bonus", "enchantment", "minecraft:fortune",
                "formula", "minecraft:ore_drops");
    }
}
