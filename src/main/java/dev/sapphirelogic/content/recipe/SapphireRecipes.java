package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 产物为蓝宝石的配方 */
public final class SapphireRecipes implements RecipeModule {
    /** 把一个蓝宝石块放在任意格子，拆回九颗蓝宝石 */
    @Override
    public void define(RecipeBook book) {
        ShapelessRecipe unpack = new ShapelessRecipe("sapphire_from_sapphire_block", "sapphire", 9);
        unpack.add("sapphire_block");
        book.add(unpack);
    }
}
