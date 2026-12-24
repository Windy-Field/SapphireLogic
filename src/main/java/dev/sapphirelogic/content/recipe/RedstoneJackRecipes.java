package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.RedstoneJackBlocks;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 在普通工作台或背包内制作信号接线端子 */
public final class RedstoneJackRecipes implements RecipeModule {
    /** 红石粉、精铜丝和金粒各一份 */
    @Override
    public void define(RecipeBook book) {
        ShapelessRecipe recipe = new ShapelessRecipe(RedstoneJackBlocks.ID, RedstoneJackBlocks.ID, 1);
        recipe.add("minecraft:redstone");
        recipe.add("copper_wire");
        recipe.add("minecraft:gold_nugget");
        book.add(recipe);
    }
}
