package dev.sapphirelogic.resonance.content.item;

import dev.sapphirelogic.tools.recipe.RecipeItems;
import dev.sapphirelogic.tools.recipe.cooking.SmeltingRecipe;

import java.util.Map;

/** 小麦粉烘焙共用原版烧炼规则，配方书把面包列在食物页 */
final class BreadRecipe extends SmeltingRecipe {
    private static final int BASE_TICKS = 200;
    private final String cookingType;

    /** 传入配方名和原版设备类型，烟熏炉的双倍速度由游戏计算 */
    BreadRecipe(String name, String cookingType) {
        super(name, "minecraft:bread", 1);
        this.cookingType = cookingType;
        ingredient(WorkshopMaterials.FLOUR);
        cookingTime(BASE_TICKS);
        experience(0.1F);
    }

    /** 选择熔炉或烟熏炉的原版配方类型 */
    @Override
    protected String type() {
        return cookingType;
    }

    /** 食物分类只适用于这两条面包配方 */
    @Override
    protected void writeIngredients(Map<String, Object> fields, RecipeItems items) {
        super.writeIngredients(fields, items);
        fields.put("category", "food");
    }
}
