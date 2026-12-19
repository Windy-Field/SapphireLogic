package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 蓝晶指示灯的合成配方 */
public final class SapphireLampRecipes implements RecipeModule {
    /** 中心放一块荧石，上下左右各放一份蓝晶粉 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe recipe = new ShapedRecipe("sapphire_lamp", "sapphire_lamp", 1);
        recipe.row(" D ");
        recipe.row("DGD");
        recipe.row(" D ");
        recipe.key("D", "sapphire_dust");
        recipe.key("G", "minecraft:glowstone");
        book.add(recipe);
    }
}
