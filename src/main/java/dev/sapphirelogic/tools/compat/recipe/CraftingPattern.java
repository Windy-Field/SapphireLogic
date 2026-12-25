package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** 让有序、无序配方共用每格的原料判断，保留原配方的空位和数量 */
abstract class CraftingPattern {
    private final Ingredient[] ingredients;
    private final String[] alternatives;
    private int occupied;
    private boolean replaceable;

    /** 仅在建立索引时检查每个槽位可以使用哪种蓝晶材料 */
    CraftingPattern(List<Ingredient> inputs) {
        ingredients = inputs.toArray(new Ingredient[0]);
        alternatives = new String[ingredients.length];
        for (int slot = 0; slot < ingredients.length; slot = slot + 1) {
            Ingredient ingredient = ingredients[slot];
            if (ingredient != null && !ingredient.isEmpty()) {
                occupied = occupied + 1;
                alternatives[slot] = CircuitMaterials.alternative(ingredient);
                if (alternatives[slot] != null) {
                    replaceable = true;
                }
            }
        }
    }

    /** 按非空格数缩小候选范围 */
    int count() {
        return occupied;
    }

    /** 没有红石材料的配方不加入索引 */
    boolean canReplace() {
        return replaceable;
    }

    /** 具体的布局规则由各自的配方类型实现 */
    abstract boolean matches(List<ItemStack> grid, int width, int height);

    /** 先按配方自己的条件匹配，失败时才尝试同一格的蓝晶材料 */
    protected boolean accepts(int slot, ItemStack stack) {
        Ingredient ingredient = ingredients[slot];
        if (ingredient == null || ingredient.isEmpty()) {
            return stack.isEmpty();
        }
        if (stack.isEmpty()) {
            return false;
        }
        if (ingredient.test(stack)) {
            return true;
        }
        String alternative = alternatives[slot];
        return alternative != null && alternative.equals(CircuitMaterials.id(stack));
    }
}
