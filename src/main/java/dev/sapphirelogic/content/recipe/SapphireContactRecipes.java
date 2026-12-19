package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 产物为蓝晶触点的配方 */
public final class SapphireContactRecipes implements RecipeModule {
    /** 同一列上方放蓝晶粉，下方放精铜丝，合成一个蓝晶触点 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe contact = new ShapedRecipe("sapphire_contact", "sapphire_contact", 1);
        contact.row("D");
        contact.row("W");
        contact.key("D", "sapphire_dust");
        contact.key("W", "copper_wire");
        book.add(contact);
    }
}
