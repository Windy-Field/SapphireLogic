package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/**
 * 用原版工作台和蓝晶电路材料制作装配台
 */
public final class AssemblyBenchRecipes implements RecipeModule {
    /**
     * 蓝晶粉置于工作台上方，两侧放精铜丝，底排两块石头夹一份红石粉
     */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe bench = new ShapedRecipe("assembly_bench", "assembly_bench", 1);
        bench.row(" D ");
        bench.row("WTW");
        bench.row("SRS");
        bench.key("D", "sapphire_dust");
        bench.key("W", "copper_wire");
        bench.key("T", "minecraft:crafting_table");
        bench.key("S", "minecraft:stone");
        bench.key("R", "minecraft:redstone");
        book.add(bench);
    }
}
