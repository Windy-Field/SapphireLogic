package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** 标准有序配方可以平移、左右镜像，不能旋转或忽略内部的空格 */
final class ShapedPattern extends CraftingPattern {
    private final int width;
    private final int height;

    /** 保存游戏配方已经裁掉空白外边距的形状 */
    ShapedPattern(List<Ingredient> inputs, int width, int height) {
        super(inputs);
        this.width = width;
        this.height = height;
    }

    /** 调用前已经核对非空格总数，图案外不可能再有多余物品 */
    @Override
    boolean matches(List<ItemStack> grid, int columns, int rows) {
        for (int top = 0; top <= rows - height; top = top + 1) {
            for (int left = 0; left <= columns - width; left = left + 1) {
                int start = top * columns + left;
                if (fits(grid, columns, start, false) || fits(grid, columns, start, true)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 从给定的左上角开始逐格对照，镜像时只反转各行的列号 */
    private boolean fits(List<ItemStack> grid, int columns, int start, boolean mirrored) {
        for (int row = 0; row < height; row = row + 1) {
            for (int column = 0; column < width; column = column + 1) {
                int sourceColumn = column;
                if (mirrored) {
                    sourceColumn = width - 1 - column;
                }
                int slot = row * width + sourceColumn;
                ItemStack stack = grid.get(start + row * columns + column);
                if (!accepts(slot, stack)) {
                    return false;
                }
            }
        }
        return true;
    }
}
