package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;
import dev.sapphirelogic.tools.recipe.cooking.BlastingRecipe;
import dev.sapphirelogic.tools.recipe.cooking.SmeltingRecipe;

/** 产物为蓝宝石的配方 */
public final class SapphireRecipes implements RecipeModule {
    /** 拆开储存块，或烧炼精准采集带回的矿石 */
    @Override
    public void define(RecipeBook book) {
        ShapelessRecipe unpack = new ShapelessRecipe("sapphire_from_sapphire_block", "sapphire", 9);
        unpack.add("sapphire_block");
        book.add(unpack);

        // 两种石质都烧出一颗宝石，保留原来的烧炼时间和经验
        addFurnace(book, new SmeltingRecipe("sapphire_from_smelting", "sapphire", 1));
        addFurnace(book, new BlastingRecipe("sapphire_from_blasting", "sapphire", 1));
    }

    /** 使用模组自己的标签，不接管其他模组的蓝宝石矿石 */
    private void addFurnace(RecipeBook book, SmeltingRecipe recipe) {
        recipe.ingredient("#sapphirelogic:sapphire_ores");
        recipe.experience(0.7F);
        book.add(recipe);
    }
}
