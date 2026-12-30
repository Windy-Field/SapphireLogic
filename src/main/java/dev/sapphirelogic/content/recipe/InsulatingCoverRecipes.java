package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 皮革包边的玻璃盖板，在背包合成栏也可以做 */
public final class InsulatingCoverRecipes implements RecipeModule {
    /** 一张皮革和一块玻璃板合成四块盖板 */
    @Override
    public void define(RecipeBook book) {
        ShapelessRecipe cover = new ShapelessRecipe("insulating_cover", "insulating_cover", 4);
        cover.add("minecraft:leather");
        cover.add("minecraft:glass_pane");
        book.add(cover);
    }
}
