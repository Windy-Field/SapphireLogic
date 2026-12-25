package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

/** 将旧版的配方对象和原料列表交给共享索引 */
public final class RecipePlatform {
    /** 保留原注册名和产物，不向配方管理器注入重复的配方 */
    public static RecipeIndex<Recipe<?>> build(RecipeManager manager, Level level) {
        RecipeIndex<Recipe<?>> index = new RecipeIndex<>();
        populate(index, manager.getRecipes(), level);
        return index;
    }

    /** 从游戏管理器或客户端同步的配方中提取同一套原料和成品 */
    public static void populate(RecipeIndex<Recipe<?>> index, Iterable<Recipe<?>> recipes, Level level) {
        for (Recipe<?> recipe : recipes) {
            if (RecipeIndex.supported(recipe)) {
                ItemStack output = recipe.getResultItem(level.registryAccess());
                index.add(recipe, recipe.getId().toString(), recipe, output, recipe.getIngredients());
            }
        }
    }

    /** 只有一种物品时才属于专用原料 */
    static Item onlyItem(Ingredient ingredient) {
        ItemStack[] choices = ingredient.getItems();
        if (choices.length != 1) {
            return null;
        }
        return choices[0].getItem();
    }
}
