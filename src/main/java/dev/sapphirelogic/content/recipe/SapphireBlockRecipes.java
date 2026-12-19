package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 产物为蓝宝石块的配方 */
public final class SapphireBlockRecipes implements RecipeModule {
    /** 在工作台的九个格子中各放一颗蓝宝石，合成一个蓝宝石块 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe pack = new ShapedRecipe("sapphire_block", "sapphire_block", 1);
        pack.row("RRR");
        pack.row("RRR");
        pack.row("RRR");
        pack.key("R", "sapphire");
        book.add(pack);
    }
}
