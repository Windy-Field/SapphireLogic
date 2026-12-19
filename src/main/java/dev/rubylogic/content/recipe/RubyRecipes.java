package dev.rubylogic.content.recipe;

import dev.rubylogic.tools.recipe.RecipeBook;
import dev.rubylogic.tools.recipe.RecipeModule;
import dev.rubylogic.tools.recipe.ShapedRecipe;
import dev.rubylogic.tools.recipe.ShapelessRecipe;

/** 红晶系列的配方，新系列可以另建一个实现 RecipeModule 的类 */
public final class RubyRecipes implements RecipeModule {
    /**
     * 在这里向配方表添加规则，参数依次是配方名、产物 ID、产物数量
     * 本模组的物品只写 ruby，原版物品写完整 ID，例如 minecraft:stick
     */
    @Override
    public void define(RecipeBook book) {
        // 【有序】每行对应工作台的一排，R 代表红晶，空格代表不放物品
        ShapedRecipe pack = book.shaped("ruby_block", "ruby_block", 1); // 第一个参数为配方 ID，第二个参数为合成出的已注册物品（原版物品需加上“minecraft:”前缀）
        pack.row("RRR");
        pack.row("RRR");
        pack.row("RRR");
        pack.key("R", "ruby");

        // 【无序】一个红晶块放在任意格子，拆回九颗红晶
        ShapelessRecipe unpack = book.shapeless("ruby_from_ruby_block", "ruby", 9);
        unpack.add("ruby_block");

        // 【在这里加新配方】例如把一颗红晶和一根木棍合成四支火把
        // ShapelessRecipe torches = book.shapeless("ruby_torches", "minecraft:torch", 4);
        // torches.add("ruby");
        // torches.add("minecraft:stick");
    }
}
