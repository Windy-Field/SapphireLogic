package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 产物为精铜丝的配方 */
public final class CopperWireRecipes implements RecipeModule {
    /** 工作台中心放蓝晶粉，上下左右各放一块铜锭，合成六卷精铜丝 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe wire = new ShapedRecipe("copper_wire", "copper_wire", 6);
        wire.row(" C ");
        wire.row("CRC");
        wire.row(" C ");
        wire.key("C", "minecraft:copper_ingot");
        wire.key("R", "sapphire_dust");
        book.add(wire);
    }
}
