package dev.sapphirelogic.tools.recipe;

import dev.sapphirelogic.tools.JsonFiles;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 将校验完成的配方写到数据包目录，无需判断配方属于哪种设备 */
public final class RecipeGenerator {
    private final String namespace;
    private final JsonFiles data;

    /** 保存模组 ID 和负责写入 JSON 的工具 */
    public RecipeGenerator(String namespace, JsonFiles data) {
        this.namespace = namespace;
        this.data = data;
    }

    /** 接收完整的配方数据，清理上次构建生成的文件后逐条写入 */
    public void generate(List<RecipeData> recipes) throws IOException {
        data.clear(namespace + "/recipe");
        data.clear(namespace + "/advancement/recipes");
        for (RecipeData recipe : recipes) {
            writeRecipe(recipe.name, recipe.unlockItem, recipe.fields);
        }
    }

    /** 让玩家获得原料后在配方书中看到对应配方 */
    private void writeRecipe(String name, String ingredient, Map<String, Object> recipe) throws IOException {
        data.writeDefault(namespace + "/recipe/" + name + ".json", recipe);
        Map<String, String> predicate = Map.of("items", ingredient);
        Map<String, Object> trigger = new LinkedHashMap<>();
        trigger.put("trigger", "minecraft:inventory_changed");
        trigger.put("conditions", Map.of("items", List.of(predicate)));
        String recipeId = namespace + ":" + name;
        Map<String, Object> advancement = new LinkedHashMap<>();
        advancement.put("parent", "minecraft:recipes/root");
        advancement.put("criteria", Map.of("has_material", trigger));
        advancement.put("rewards", Map.of("recipes", List.of(recipeId)));
        data.writeDefault(namespace + "/advancement/recipes/" + name + ".json", advancement);
    }
}
