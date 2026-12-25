package dev.sapphirelogic.tools.recipe;

import dev.sapphirelogic.tools.JsonFiles;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 将校验完成的配方写到数据包目录，无需判断配方属于哪种设备 */
public final class RecipeGenerator {
    private final Gson gson = new Gson();
    private final String namespace;
    private final JsonFiles data;

    /** 保存模组 ID 和负责写入 JSON 的工具 */
    public RecipeGenerator(String namespace, JsonFiles data) {
        this.namespace = namespace;
        this.data = data;
    }

    /** 接收完整的配方数据，清理上次构建生成的文件后逐条写入 */
    public void generate(List<RecipeData> recipes) throws IOException {
        data.clear(namespace + "/recipes");
        data.clear(namespace + "/advancements/recipes");
        for (RecipeData recipe : recipes) {
            writeRecipe(recipe.name, recipe.unlockItem, recipe.fields);
        }
    }

    /** 旧版配方原料需要明确标出物品或标签，保持通用配方定义不变 */
    private JsonObject legacyRecipe(Map<String, Object> recipe) {
        JsonObject result = gson.toJsonTree(recipe).getAsJsonObject();
        // 旧版烧炼只接受物品名，工作台则使用 item 和 count
        JsonObject product = result.getAsJsonObject("result");
        String id = product.remove("id").getAsString();
        if (result.has("ingredient")) {
            result.addProperty("result", id);
        } else {
            product.addProperty("item", id);
        }
        if (result.has("key")) {
            JsonObject symbols = result.getAsJsonObject("key");
            for (String key : symbols.keySet()) {
                symbols.add(key, ingredient(symbols.get(key)));
            }
        }
        if (result.has("ingredients")) {
            JsonArray ingredients = new JsonArray();
            for (JsonElement entry : result.getAsJsonArray("ingredients")) {
                ingredients.add(ingredient(entry));
            }
            result.add("ingredients", ingredients);
        }
        if (result.has("ingredient")) {
            result.add("ingredient", ingredient(result.get("ingredient")));
        }
        return result;
    }

    /** 去掉标签名称开头的井号，保留原始命名空间 */
    private JsonObject ingredient(JsonElement entry) {
        JsonObject result = new JsonObject();
        String id = entry.getAsString();
        if (id.startsWith("#")) {
            result.addProperty("tag", id.substring(1));
        } else {
            result.addProperty("item", id);
        }
        return result;
    }

    /** 让玩家获得原料后在配方书中看到对应配方 */
    private void writeRecipe(String name, String ingredient, Map<String, Object> recipe) throws IOException {
        data.writeDefault(namespace + "/recipes/" + name + ".json", legacyRecipe(recipe));
        Map<String, Object> predicate = Map.of("items", List.of(ingredient));
        if (ingredient.startsWith("#")) {
            predicate = Map.of("tag", ingredient.substring(1));
        }
        Map<String, Object> trigger = new LinkedHashMap<>();
        trigger.put("trigger", "minecraft:inventory_changed");
        trigger.put("conditions", Map.of("items", List.of(predicate)));
        String recipeId = namespace + ":" + name;
        Map<String, Object> advancement = new LinkedHashMap<>();
        advancement.put("parent", "minecraft:recipes/root");
        advancement.put("criteria", Map.of("has_material", trigger));
        advancement.put("rewards", Map.of("recipes", List.of(recipeId)));
        data.writeDefault(namespace + "/advancements/recipes/" + name + ".json", advancement);
    }
}
