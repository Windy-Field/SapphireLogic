package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 产物为蓝晶粉的配方，两种原料组合都可以在背包里合成 */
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
    }
}
