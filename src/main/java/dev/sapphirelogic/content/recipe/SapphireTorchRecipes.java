package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 两种火把各自使用同色粉末 */
public final class SapphireTorchRecipes implements RecipeModule {
    /** 在背包同一列的木棍上放一份蓝晶粉 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe torch = new ShapedRecipe("sapphire_torch", "sapphire_torch", 1);
        torch.row("D");
        torch.row("S");
        torch.key("D", "sapphire_dust");
        torch.key("S", "minecraft:stick");
        book.add(torch);
    }
}
