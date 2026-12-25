package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** 无序配方中每个输入格只能使用一次，即使同一个物品满足多个标签 */
final class ShapelessPattern extends CraftingPattern {
    /** 无序原料清单不包含空位 */
    ShapelessPattern(List<Ingredient> inputs) {
        super(inputs);
    }

    /** 给每个实际物品分配一个不同的配方原料格 */
    @Override
    boolean matches(List<ItemStack> grid, int width, int height) {
        ItemStack[] assigned = new ItemStack[count()];
        for (ItemStack stack : grid) {
            if (!stack.isEmpty() && !assign(stack, assigned, new boolean[count()])) {
                return false;
            }
        }
        return true;
    }

    /** 格子被占用时，先尝试把原物品移到其他合适位置，避免宽泛标签抢走专用原料 */
    private boolean assign(ItemStack stack, ItemStack[] assigned, boolean[] visited) {
        for (int slot = 0; slot < count(); slot = slot + 1) {
            if (visited[slot] || !accepts(slot, stack)) {
                continue;
            }
            visited[slot] = true;
            if (assigned[slot] == null || assign(assigned[slot], assigned, visited)) {
                assigned[slot] = stack;
                return true;
            }
        }
        return false;
    }
}
