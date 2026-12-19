package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 蓝晶拉杆的合成配方 */
public final class SapphireLeverRecipes implements RecipeModule {
    /** 把蓝晶触点和原版拉杆放在任意两个格子里 */
    @Override
    public void define(RecipeBook book) {
        ShapelessRecipe recipe = new ShapelessRecipe("sapphire_lever", "sapphire_lever", 1);
        recipe.add("sapphire_contact");
        recipe.add("minecraft:lever");
        book.add(recipe);
    }
}
