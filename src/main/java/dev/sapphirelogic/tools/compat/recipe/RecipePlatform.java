package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/** 读取 26.4 的注册键和带可选空格的配方布局 */
public final class RecipePlatform {
    /** 从游戏已经加载的标准配方建立索引，数据包和模组提供的配方走相同流程 */
    public static RecipeIndex<RecipeHolder<?>> build(RecipeManager manager, Level level) {
        RecipeIndex<RecipeHolder<?>> index = new RecipeIndex<>();
        populate(index, manager.getRecipes(), level);
        return index;
    }

    /** 从游戏管理器或客户端同步的配方中提取同一套原料和成品 */
    public static void populate(RecipeIndex<RecipeHolder<?>> index, Iterable<RecipeHolder<?>> recipes, Level level) {
        for (RecipeHolder<?> entry : recipes) {
            Recipe<?> recipe = entry.value();
            if (!RecipeIndex.supported(recipe)) {
                continue;
            }
            // 新版空标签代表缺少必要原料，不能把它当作允许留空的格子
            if (recipe.placementInfo().isImpossibleToPlace()) {
                continue;
            }
            List<Ingredient> inputs = new ArrayList<>();
            ItemStack output;
            if (recipe instanceof ShapedRecipe) {
                ShapedRecipe shaped = (ShapedRecipe) recipe;
                for (Optional<Ingredient> slot : shaped.getIngredients()) {
                    inputs.add(slot.orElse(null));
                }
                output = shaped.assemble(CraftingInput.EMPTY);
            } else {
                inputs.addAll(recipe.placementInfo().ingredients());
                output = ((ShapelessRecipe) recipe).assemble(CraftingInput.EMPTY);
            }
            index.add(entry, entry.id().identifier().toString(), recipe, output, inputs);
        }
    }

    /** 只取唯一可用的原料，避免给含有任意其他粉末的标签扩大匹配范围 */
    static Item onlyItem(Ingredient ingredient) {
        Iterator<Holder<Item>> choices = ingredient.items().iterator();
        if (!choices.hasNext()) {
            return null;
        }
        Item first = choices.next().value();
        if (choices.hasNext()) {
            return null;
        }
        return first;
    }
}
