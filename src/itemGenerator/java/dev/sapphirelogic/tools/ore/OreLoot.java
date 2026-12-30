package dev.sapphirelogic.tools.ore;

import java.util.List;
import java.util.Map;

/** 精准采集时保留矿石，正常挖掘时掉一颗宝石，时运按原版钻石矿计算 */
public final class OreLoot {
    /** 精准采集优先，只有掉落宝石时才应用时运和爆炸衰减 */
    public static Map<String, Object> table(String block, String gemId) {
        Map<String, Object> silk = Map.of("type", "minecraft:item", "name", block,
                "condition", "minecraft:tool/can_silk_touch");
        Map<String, Object> gem = Map.of("type", "minecraft:item", "name", gemId,
                "modifier", List.of(fortune(), Map.of("type", "minecraft:explosion_decay")));
        Map<String, Object> choice = Map.of("type", "minecraft:alternatives", "children", List.of(silk, gem));
        Map<String, Object> pool = Map.of("rolls", 1, "entries", List.of(choice));
        return Map.of("type", "minecraft:block", "pools", List.of(pool));
    }

    /** 直接交给游戏计算宝石数量，避免各版本各自维护时运概率 */
    private static Map<String, Object> fortune() {
        return Map.of("type", "minecraft:apply_bonus", "enchantment", "minecraft:fortune",
                "formula", "minecraft:ore_drops");
    }
}
