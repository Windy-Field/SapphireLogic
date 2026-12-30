package dev.sapphirelogic.tools.ore;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** 直接核对当前游戏版本的数据，避免测试再维护一套矿脉参数 */
public final class OreResourceCheck {
    /** 普通地形与冰洞分别检查，两个石质变体都要验证精准采集 */
    public static void main(String[] args) throws IOException {
        for (String prefix : List.of("ore_", "ice_cave_ore_")) {
            compare("worldgen/feature/" + prefix + "redstone");
            compare("worldgen/placed_feature/" + prefix + "redstone");
            compare("worldgen/placed_feature/" + prefix + "redstone_lower");
        }
        compare("loot_table/blocks/diamond_ore");
        compare("loot_table/blocks/deepslate_diamond_ore");
        checkOreTags();
        checkCooking("smelting");
        checkCooking("blasting");
    }

    /** 矿脉仍按红石分布，掉落和时运逐项对照当前游戏版本的钻石矿 */
    private static void compare(String path) throws IOException {
        String target = path.replace("redstone", "sapphire").replace("diamond", "sapphire");
        JsonObject original = read("minecraft", path);
        JsonObject actual = read("sapphirelogic", target);
        // 随机序列归各个模组自己管理，不要求两种矿石每次掉落数量相同
        original.remove("random_sequence");
        actual.remove("random_sequence");
        String expected = original.toString();
        expected = expected.replace("minecraft:deepslate_redstone_ore", "sapphirelogic:deepslate_sapphire_ore");
        expected = expected.replace("minecraft:redstone_ore", "sapphirelogic:sapphire_ore");
        expected = expected.replace("minecraft:ice_cave_ore_redstone", "sapphirelogic:ice_cave_ore_sapphire");
        expected = expected.replace("minecraft:ore_redstone", "sapphirelogic:ore_sapphire");
        expected = expected.replace("minecraft:deepslate_diamond_ore", "sapphirelogic:deepslate_sapphire_ore");
        expected = expected.replace("minecraft:diamond_ore", "sapphirelogic:sapphire_ore");
        expected = expected.replace("minecraft:diamond", "sapphirelogic:sapphire");
        if (!JsonParser.parseString(expected).equals(actual)) {
            throw new AssertionError(target + " 与原版参考数据不一致 " + path);
        }
    }

    /** 两种矿石都要满足原版的镐与工具等级要求，同时供其他模组查找 */
    private static void checkOreTags() throws IOException {
        for (String tool : List.of("mineable/pickaxe", "needs_iron_tool")) {
            checkPair(read("minecraft", "tags/block/" + tool), tool);
        }
        for (String type : List.of("block", "item")) {
            checkPair(read("c", "tags/" + type + "/ores/sapphire"), type);
            checkPair(read("c", "tags/" + type + "/ore_rates/singular"), type);
            checkPair(read("sapphirelogic", "tags/" + type + "/sapphire_ores"), type);
        }
    }

    /** 检查标签确实同时包含普通矿石和深层矿石 */
    private static void checkPair(JsonObject tag, String name) {
        for (String block : List.of("sapphire_ore", "deepslate_sapphire_ore")) {
            String id = "sapphirelogic:" + block;
            if (!tag.getAsJsonArray("values").contains(new JsonPrimitive(id))) {
                throw new AssertionError(name + " 缺少 " + id);
            }
        }
    }

    /** 两种烧炼方式的产物、时间和经验都要与原版一致 */
    private static void checkCooking(String type) throws IOException {
        JsonObject vanilla = read("minecraft", "recipe/redstone_from_" + type + "_redstone_ore");
        JsonObject recipe = read("sapphirelogic", "recipe/sapphire_from_" + type);
        for (String field : List.of("type", "experience", "cookingtime")) {
            if (!vanilla.get(field).equals(recipe.get(field))) {
                throw new AssertionError(type + " 的 " + field + " 不符合原版");
            }
        }
        JsonObject result = recipe.getAsJsonObject("result");
        if (!recipe.get("ingredient").getAsString().equals("#sapphirelogic:sapphire_ores")
                || !result.get("id").getAsString().equals("sapphirelogic:sapphire")
                || result.get("count").getAsInt() != 1) {
            throw new AssertionError(type + " 应将一块矿石烧成一颗蓝宝石");
        }
    }

    /** 读取 Gradle 已提供的游戏和模组资源，不依赖本机原版源码目录 */
    private static JsonObject read(String namespace, String name) throws IOException {
        String path = "/data/" + namespace + "/" + name + ".json";
        try (InputStream input = OreResourceCheck.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IOException("找不到矿石数据 " + path);
            }
            InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
