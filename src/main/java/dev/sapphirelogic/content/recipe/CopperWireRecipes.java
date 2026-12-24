package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 精铜丝共用一条配方，背包和工作台都能制作 */
public final class CopperWireRecipes implements RecipeModule {
    /** 两个铜锭横向相邻，产出四卷精铜丝 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe wire = new ShapedRecipe("copper_wire", "copper_wire", 4);
        wire.row("CC");
        wire.key("C", "minecraft:copper_ingot");
        book.add(wire);
    }
}
