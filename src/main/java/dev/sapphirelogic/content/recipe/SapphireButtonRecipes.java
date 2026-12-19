package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 蓝晶按钮的合成配方 */
public final class SapphireButtonRecipes implements RecipeModule {
    /** 把蓝晶触点和原版石按钮放在任意两个格子里 */
    @Override
    public void define(RecipeBook book) {
        ShapelessRecipe recipe = new ShapelessRecipe("sapphire_button", "sapphire_button", 1);
        recipe.add("sapphire_contact");
        recipe.add("minecraft:stone_button");
        book.add(recipe);
    }
}
