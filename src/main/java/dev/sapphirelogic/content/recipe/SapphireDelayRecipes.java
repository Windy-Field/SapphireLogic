package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.SapphireDelayBlocks;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 两端各用一个蓝晶触点，精铜丝连接输入和输出 */
public final class SapphireDelayRecipes implements RecipeModule {
    /** 在工作台上把紫水晶碎片放在铜丝上方，用三块石头做底板 */
    @Override
    public void define(RecipeBook book) {
        String id = SapphireDelayBlocks.ID;
        ShapedRecipe recipe = new ShapedRecipe(id, id, 1);
        recipe.row(" A ");
        recipe.row("CWC");
        recipe.row("SSS");
        recipe.key("A", "minecraft:amethyst_shard");
        recipe.key("C", "sapphire_contact");
        recipe.key("W", "copper_wire");
        recipe.key("S", "minecraft:stone");
        book.add(recipe);
    }
}
