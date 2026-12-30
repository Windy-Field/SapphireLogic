package dev.sapphirelogic.tools.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sapphirelogic.tools.JsonFiles;
import dev.sapphirelogic.tools.compat.ProtectedNames;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.JarURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** 从当前游戏版本的配方中提取红石原料，只在模组自己的命名空间增加替代配方 */
public final class CircuitRecipes {
    private static final Map<String, String> MATERIALS = Map.of(
            "minecraft:redstone", "sapphire_dust",
            "minecraft:redstone_torch", "sapphire_torch"
    );
    private final String namespace;
    private final JsonFiles data;
    private final List<String> unlocks = new ArrayList<>();
    private final String folder;
    private final String itemTags;

    /** 通过原版活塞配方判断资源目录，1.21.1 起使用单数 */
    public CircuitRecipes(String namespace, JsonFiles data) {
        this.namespace = namespace;
        this.data = data;
        if (getClass().getResource("/data/minecraft/recipe/piston.json") != null) {
            folder = "recipe";
            itemTags = "tags/item/";
        } else {
            folder = "recipes";
            itemTags = "tags/items/";
        }
    }

    /** 只读取游戏本身的资源，不扫描整合包和第三方模组 */
    public void generate() throws IOException {
        String root = "data/minecraft/" + folder + "/";
        URL piston = getClass().getResource("/" + root + "piston.json");
        if (piston == null) {
            throw new IOException("找不到原版活塞配方");
        }
        JarURLConnection source = (JarURLConnection) piston.openConnection();
        source.setUseCaches(false);
        try (JarFile game = source.getJarFile()) {
            Enumeration<JarEntry> entries = game.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String path = entry.getName();
                if (path.startsWith(root) && path.endsWith(".json")) {
                    String name = path.substring(root.length(), path.length() - 5);
                    readRecipe(game, entry, name);
                }
            }
        }
        writeMaterials();
        writeUnlocks();
    }

    /** 有序合成只看原料表，酿造只看试剂，绝不把产物中的红石粉当原料 */
    private void readRecipe(JarFile game, JarEntry entry, String name) throws IOException {
        JsonObject recipe;
        try (InputStreamReader input = new InputStreamReader(game.getInputStream(entry), StandardCharsets.UTF_8)) {
            recipe = JsonParser.parseReader(input).getAsJsonObject();
        }
        String type = recipe.get("type").getAsString();
        if (type.equals("minecraft:crafting_shaped") && substitute(recipe, name)) {
            String id = "circuit_" + name;
            unlocks.add(namespace + ":" + id);
            data.writeDefault(namespace + "/" + folder + "/" + id + ".json", recipe);
        }
        if (type.equals("minecraft:brewing")) {
            JsonObject reagent = recipe.getAsJsonObject("reagent");
            if (reagent.has("item") && reagent.get("item").getAsString().equals("minecraft:redstone")) {
                reagent.addProperty("item", namespace + ":sapphire_dust");
                String id = name.replace('/', '_');
                data.writeDefault(namespace + "/" + folder + "/" + id + ".json", recipe);
            }
        }
    }

    /** 只有一格时直接换成蓝晶原料，多格时逐格任选红石或蓝晶 */
    private boolean substitute(JsonObject recipe, String name) {
        // 红石专用设备的所有原料都保持原样，包括火把
        String output = itemId(recipe.get("result"));
        if (ProtectedNames.redstoneId(output) || ProtectedNames.redstoneId("minecraft:" + name)) {
            return false;
        }
        JsonObject key = recipe.getAsJsonObject("key");
        int slots = 0;
        for (JsonElement row : recipe.getAsJsonArray("pattern")) {
            for (char symbol : row.getAsString().toCharArray()) {
                String ingredient = itemId(key.get(String.valueOf(symbol)));
                if (MATERIALS.containsKey(ingredient)) {
                    slots = slots + 1;
                }
            }
        }
        if (slots == 0) {
            return false;
        }
        for (Map.Entry<String, JsonElement> pair : key.entrySet()) {
            JsonElement value = pair.getValue();
            String material = MATERIALS.get(itemId(value));
            if (material != null) {
                String id = namespace + ":" + material;
                if (slots > 1) {
                    id = namespace + ":alternatives/" + material;
                }
                if (value.isJsonObject()) {
                    JsonObject replacement = new JsonObject();
                    if (slots > 1) {
                        replacement.addProperty("tag", id);
                    } else {
                        replacement.addProperty("item", id);
                    }
                    pair.setValue(replacement);
                } else if (slots > 1) {
                    key.addProperty(pair.getKey(), "#" + id);
                } else {
                    key.addProperty(pair.getKey(), id);
                }
            }
        }
        return true;
    }

    /** 旧版把物品写成对象，新版用字符串。空位、标签和其他原料保持原样 */
    private String itemId(JsonElement value) {
        if (value == null) {
            return "";
        }
        if (value.isJsonPrimitive()) {
            return value.getAsString();
        }
        if (value.isJsonObject() && value.getAsJsonObject().has("id")) {
            return value.getAsJsonObject().get("id").getAsString();
        }
        if (value.isJsonObject() && value.getAsJsonObject().has("item")) {
            return value.getAsJsonObject().get("item").getAsString();
        }
        return "";
    }

    /** 局部标签仅供新配方使用，保留原版红石粉标签的含义 */
    private void writeMaterials() throws IOException {
        for (Map.Entry<String, String> pair : MATERIALS.entrySet()) {
            String path = namespace + "/" + itemTags + "alternatives/" + pair.getValue() + ".json";
            List<String> values = List.of(pair.getKey(), namespace + ":" + pair.getValue());
            data.writeDefault(path, Map.of("replace", false, "values", values));
        }
    }

    /** 拿到蓝晶粉后即可查阅当前版本的机器配方 */
    private void writeUnlocks() throws IOException {
        if (!unlocks.contains(namespace + ":circuit_piston") || !unlocks.contains(namespace + ":circuit_activator_rail")) {
            throw new IOException("蓝晶替代配方缺少活塞或激活铁轨");
        }
        unlocks.sort(String.CASE_INSENSITIVE_ORDER);
        String advancements = "advancement";
        Object dust = namespace + ":sapphire_dust";
        if (folder.equals("recipes")) {
            advancements = "advancements";
            dust = List.of(dust);
        }
        Map<String, Object> predicate = Map.of("items", dust);
        Map<String, Object> conditions = Map.of("items", List.of(predicate));
        Map<String, Object> trigger = Map.of("trigger", "minecraft:inventory_changed", "conditions", conditions);
        String path = namespace + "/" + advancements + "/recipes/circuit_parts.json";
        data.writeDefault(path, Map.of("parent", "minecraft:recipes/root",
                "criteria", Map.of("has_dust", trigger), "rewards", Map.of("recipes", unlocks)));
    }
}
