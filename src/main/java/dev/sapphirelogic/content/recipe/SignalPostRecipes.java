package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.SignalPostBlocks;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 接线柱要沿途逐格铺设，一批做四根 */
public final class SignalPostRecipes implements RecipeModule {
    private static final int BATCH = 4;

    /** 精铜丝导通内部四路，绝缘盖板隔开相邻的两排柱子 */
    @Override
    public void define(RecipeBook book) {
        String post = SignalPostBlocks.ID;
        ShapelessRecipe recipe = new ShapelessRecipe(post, post, BATCH);
        recipe.add("copper_wire", 2);
        recipe.add("sapphire_contact");
        recipe.add("insulating_cover");
        book.add(recipe);
    }
}
