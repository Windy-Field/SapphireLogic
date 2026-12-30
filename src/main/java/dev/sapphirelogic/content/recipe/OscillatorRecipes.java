package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 用原版工作台装配晶体、导线和石质底板 */
public final class OscillatorRecipes implements RecipeModule {
    /** 上方放紫水晶，中间两卷铜丝夹一份蓝晶粉，底部并排放三块石头 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe oscillator = new ShapedRecipe("amethyst_oscillator", "amethyst_oscillator", 1);
        oscillator.row(" A ");
        oscillator.row("WDW");
        oscillator.row("SSS");
        oscillator.key("A", "minecraft:amethyst_shard");
        oscillator.key("W", "copper_wire");
        oscillator.key("D", "sapphire_dust");
        oscillator.key("S", "minecraft:stone");
        book.add(oscillator);
    }
}
