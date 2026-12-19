package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.Recipe;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeData;
import dev.sapphirelogic.tools.recipe.RecipeItems;
import dev.sapphirelogic.tools.recipe.RecipeModule;

import java.util.LinkedHashMap;
import java.util.Map;

/** 构建检查专用的独立模块，模拟新增一种配方，不会打包到游戏里 */
public final class CuttingExample implements RecipeModule {
    /** 使用另一个模块登记的材料，验证模块之间可以共用注册名 */
    @Override
    public void define(RecipeBook book) {
        SampleCut cut = new SampleCut();
        book.add(cut);
    }

    /** 直接继承通用配方，验证配方书不需要认识切石机的字段 */
    private static final class SampleCut extends Recipe {
        /** 使用独立的配方名，避免与工作台配方重名 */
        private SampleCut() {
            super("sample_cut");
        }

        /** 生成切石配方的数据，获得原料时解锁 */
        @Override
        public RecipeData build(RecipeItems items) {
            String input = items.resolveIngredient(name, "sample_block");
            String output = items.resolve(name, "sample");
            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("type", "minecraft:stonecutting");
            fields.put("ingredient", input);
            fields.put("result", Map.of("id", output, "count", 1));
            return new RecipeData(name, input, fields);
        }
    }
}
