package dev.sapphirelogic.tools.ore;

import java.util.List;
import java.util.Map;

/** 精准采集时保留矿石，正常挖掘时按原版红石矿的规则计算粉末数量 */
public final class OreLoot {
    private static final int MIN_DUST = 4;
    private static final int MAX_DUST = 5;

    /** 先检查精准采集，否则按基础数量、时运、爆炸衰减的顺序计算 */
    public static Map<String, Object> table(String block, String dust) {
        Map<String, Object> silk = Map.of("type", "minecraft:item", "name", block,
                "conditions", List.of(silkTouch()));
        Map<String, Object> powder = Map.of("type", "minecraft:item", "name", dust,
                "functions", List.of(amount(), fortune(), Map.of("function", "minecraft:explosion_decay")));
        Map<String, Object> choice = Map.of("type", "minecraft:alternatives", "children", List.of(silk, powder));
        Map<String, Object> pool = Map.of("rolls", 1, "bonus_rolls", 0, "entries", List.of(choice));
        return Map.of("type", "minecraft:block", "pools", List.of(pool));
    }

    /** 用原版工具谓词检查精准采集附魔 */
    private static Map<String, Object> silkTouch() {
        Map<String, Object> enchantment = Map.of("enchantments", "minecraft:silk_touch", "levels", Map.of("min", 1));
        Map<String, Object> predicates = Map.of("minecraft:enchantments", List.of(enchantment));
        return Map.of("condition", "minecraft:match_tool", "predicate", Map.of("predicates", predicates));
    }

    /** 普通铁镐每次随机获得四到五份粉末 */
    private static Map<String, Object> amount() {
        Map<String, Object> count = Map.of("type", "minecraft:uniform", "min", MIN_DUST, "max", MAX_DUST);
        return Map.of("function", "minecraft:set_count", "add", false, "count", count);
    }

    /** 时运额外增加零到附魔等级份粉末，不按倍数翻倍 */
    private static Map<String, Object> fortune() {
        return Map.of("function", "minecraft:apply_bonus", "enchantment", "minecraft:fortune",
                "formula", "minecraft:uniform_bonus_count", "parameters", Map.of("bonusMultiplier", 1));
    }
}
