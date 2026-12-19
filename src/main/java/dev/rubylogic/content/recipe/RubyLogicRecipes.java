package dev.rubylogic.content.recipe;

import dev.rubylogic.tools.recipe.RecipeBook;
import dev.rubylogic.tools.recipe.RecipeModule;
import dev.rubylogic.tools.recipe.ShapedRecipe;
import dev.rubylogic.tools.recipe.ShapelessRecipe;

/** 红晶电路的材料配方，全部可以在背包的两行两列合成栏里完成 */
public final class RubyLogicRecipes implements RecipeModule {
    /** 【接口固定】每条配方依次填写配方名、产物 ID 和产物数量 */
    @Override
    public void define(RecipeBook book) {
        // 【无序】一颗红晶磨成四份红晶粉
        ShapelessRecipe dust = book.shapeless("ruby_dust", "ruby_dust", 4);
        dust.add("ruby");

        // 【无序】没有红晶时，生存模式也能用紫水晶碎片和红石粉起步
        ShapelessRecipe blend = book.shapeless("ruby_dust_from_amethyst", "ruby_dust", 2);
        blend.add("minecraft:amethyst_shard");
        blend.add("minecraft:redstone");

        // 【有序】两块铜锭放在对角，两个方向都可以
        ShapedRecipe wire = book.shaped("copper_wire", "copper_wire", 6);
        wire.row("C ");
        wire.row(" C");
        wire.key("C", "minecraft:copper_ingot");

        // 【有序】上方放红晶粉，下方放精铜丝
        ShapedRecipe contact = book.shaped("ruby_contact", "ruby_contact", 1);
        contact.row("D");
        contact.row("W");
        contact.key("D", "ruby_dust");
        contact.key("W", "copper_wire");
    }
}
