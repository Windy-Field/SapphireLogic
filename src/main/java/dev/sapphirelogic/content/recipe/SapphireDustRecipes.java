package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;
import dev.sapphirelogic.tools.recipe.cooking.BlastingRecipe;
import dev.sapphirelogic.tools.recipe.cooking.SmeltingRecipe;

/** 蓝晶粉可由背包合成，也可以烧炼精准采集带回的矿石 */
public final class SapphireDustRecipes implements RecipeModule {
    /** 同一产物可以有多条配方，每条配方都要有独立的配方名 */
    @Override
    public void define(RecipeBook book) {
        // 【无序】一颗蓝宝石磨成四份蓝晶粉
        ShapelessRecipe dust = new ShapelessRecipe("sapphire_dust", "sapphire_dust", 4);
        dust.add("sapphire");
        book.add(dust);

        // 【无序】没有蓝宝石时，生存模式也能用紫水晶碎片和红石粉起步
        ShapelessRecipe blend = new ShapelessRecipe("sapphire_dust_from_amethyst", "sapphire_dust", 2);
        blend.add("minecraft:amethyst_shard");
        blend.add("minecraft:redstone");
        book.add(blend);

        // 两种石质的矿石都可烧炼，沿用 26.4 红石矿石的产量和经验
        addFurnace(book, new SmeltingRecipe("sapphire_dust_from_smelting", "sapphire_dust", 1));
        addFurnace(book, new BlastingRecipe("sapphire_dust_from_blasting", "sapphire_dust", 1));
    }

    /** 使用模组自己的标签，不接管其他模组的蓝宝石矿石 */
    private void addFurnace(RecipeBook book, SmeltingRecipe recipe) {
        recipe.ingredient("#sapphirelogic:sapphire_ores");
        recipe.experience(0.7F);
        book.add(recipe);
    }
}
