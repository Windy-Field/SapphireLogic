package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

/** 将 1.21.1 的配方持有者和原料列表交给通用索引 */
public final class RecipePlatform {
    /** 保留原注册名和产物，不向配方管理器注入重复的配方 */
    public static RecipeIndex<RecipeHolder<?>> build(RecipeManager manager, Level level) {
        RecipeIndex<RecipeHolder<?>> index = new RecipeIndex<>();
        populate(index, manager.getRecipes(), level);
        return index;
    }

    /** 从游戏管理器或客户端同步的配方中提取同一套原料和成品 */
    public static void populate(RecipeIndex<RecipeHolder<?>> index, Iterable<RecipeHolder<?>> recipes, Level level) {
        for (RecipeHolder<?> entry : recipes) {
            Recipe<?> recipe = entry.value();
            if (RecipeIndex.supported(recipe)) {
                ItemStack output = recipe.getResultItem(level.registryAccess());
                index.add(entry, entry.id().toString(), recipe, output, recipe.getIngredients());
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
