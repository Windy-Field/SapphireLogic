package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.item.HandbookItems;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 用背包的合成栏就能做手册，捡到蓝宝石后解锁配方 */
public final class HandbookRecipes implements RecipeModule {
    /** 一颗完整的蓝宝石加一本普通书，每次合成一本手册 */
    @Override
    public void define(RecipeBook book) {
        String id = HandbookItems.ID;
        ShapelessRecipe recipe = new ShapelessRecipe(id, id, 1);
        recipe.add("sapphire");
        recipe.add("minecraft:book");
        book.add(recipe);
    }
}
