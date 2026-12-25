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
    /** 两层矿脉分别检查，两个石质变体都要验证精准采集 */
    public static void main(String[] args) throws IOException {
        // 1.18.2 和 1.19.2 把原版世界生成参数保存在代码里，没有可读取的原版矿脉文件
        if (OreResourceCheck.class.getResource("/data/minecraft/worldgen/configured_feature/ore_redstone.json") == null) {
            checkBuiltinDistribution();
        } else {
            compare("worldgen/configured_feature/ore_redstone");
            compare("worldgen/placed_feature/ore_redstone");
            compare("worldgen/placed_feature/ore_redstone_lower");
        }
        compare("loot_tables/blocks/redstone_ore");
        compare("loot_tables/blocks/deepslate_redstone_ore");
        checkOreTags();
        checkCooking("smelting");
        checkCooking("blasting");
    }

    /** 检查早期版本的两种石质、矿脉规模、频率和高度分布 */
    private static void checkBuiltinDistribution() throws IOException {
        JsonObject feature = read("sapphirelogic", "worldgen/configured_feature/ore_sapphire");
        JsonObject config = feature.getAsJsonObject("config");
        if (config.get("size").getAsInt() != 8 || config.getAsJsonArray("targets").size() != 2) {
            throw new AssertionError("两种石质的矿脉必须使用相同的规模");
        }
        checkLayer("ore_sapphire", 4, "uniform", 0, "absolute", 15);
        checkLayer("ore_sapphire_lower", 8, "trapezoid", -32, "above_bottom", 32);
    }

    /** 对照旧版红石矿的放置参数检查生成结果 */
    private static void checkLayer(String name, int attempts, String shape, int low, String anchor, int high) throws IOException {
        JsonObject layer = read("sapphirelogic", "worldgen/placed_feature/" + name);
        com.google.gson.JsonArray steps = layer.getAsJsonArray("placement");
        int count = steps.get(0).getAsJsonObject().get("count").getAsInt();
        JsonObject height = steps.get(2).getAsJsonObject().getAsJsonObject("height");
        int min = height.getAsJsonObject("min_inclusive").get("above_bottom").getAsInt();
        int max = height.getAsJsonObject("max_inclusive").get(anchor).getAsInt();
        if (count != attempts || min != low || max != high || !height.get("type").getAsString().equals("minecraft:" + shape)) {
            throw new AssertionError("矿层参数错误 " + name);
        }
    }

    /** 只换矿石、粉末和矿脉的注册名，其余条件、排列顺序和时运计算都应一致 */
    private static void compare(String path) throws IOException {
        String target = path.replace("redstone", "sapphire");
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
        expected = expected.replace("minecraft:redstone", "sapphirelogic:sapphire_dust");
        if (!JsonParser.parseString(expected).equals(actual)) {
            throw new AssertionError(target + " 与原版红石矿的规则不一致");
        }
    }

    /** 两种矿石都要满足原版的镐与工具等级要求，同时供其他模组查找 */
    private static void checkOreTags() throws IOException {
        for (String tool : List.of("mineable/pickaxe", "needs_iron_tool")) {
            checkPair(read("minecraft", "tags/blocks/" + tool), tool);
        }
        for (String type : List.of("blocks", "items")) {
            checkPair(read("c", "tags/" + type + "/ores/sapphire"), type);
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
        JsonObject vanilla = read("minecraft", "recipes/redstone_from_" + type + "_redstone_ore");
        JsonObject recipe = read("sapphirelogic", "recipes/sapphire_dust_from_" + type);
        for (String field : List.of("type", "experience", "cookingtime")) {
            if (!vanilla.get(field).equals(recipe.get(field))) {
                throw new AssertionError(type + " 的 " + field + " 不符合原版");
            }
        }
        String result = recipe.get("result").getAsString();
        if (!recipe.getAsJsonObject("ingredient").get("tag").getAsString().equals("sapphirelogic:sapphire_ores")
                || !result.equals("sapphirelogic:sapphire_dust")) {
            throw new AssertionError(type + " 应将一块矿石烧成一份蓝晶粉");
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
