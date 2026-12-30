package dev.sapphirelogic.tools.viewer;

import dev.sapphirelogic.tools.compat.recipe.CircuitMaterials;
import dev.sapphirelogic.tools.compat.recipe.RecipeIndex;
import dev.sapphirelogic.tools.compat.recipe.RecipePreview;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 让配方查看器沿用合成索引判定的原料和专属名称排除规则 */
final class AlternativePages implements RecipePreview {
    private static final String GENERATED = "sapphirelogic:circuit_";
    private final ItemStack dust = WorkbenchMenu.stack("sapphire_dust", 1);
    private final ItemStack torch = WorkbenchMenu.stack("sapphire_torch", 1);
    private final Set<String> vanilla = new HashSet<>();
    private final List<ViewerRecipe> pages = new ArrayList<>();
    private final List<ViewerRecipe> pending = new ArrayList<>();

    /** 数据包移除某条原版替代配方时，对应的展示页也应消失 */
    void record(String id) {
        if (id.startsWith(GENERATED)) {
            vanilla.add("minecraft:" + id.substring(GENERATED.length()));
        }
    }

    /** 先查原始原料条件，不把粉末替换规则算进来 */
    @Override
    public boolean hasBlueInput(List<Ingredient> inputs) {
        for (Ingredient ingredient : inputs) {
            if (ingredient != null && (ingredient.test(dust) || ingredient.test(torch))) {
                return true;
            }
        }
        return false;
    }

    /** 原版只展示确实生成过的替代配方 */
    @Override
    public boolean hasVanillaAlternative(String id) {
        return vanilla.contains(id);
    }

    /** 同一个槽轮流展示原材料与蓝晶材料，空位保留在原来的位置 */
    @Override
    public void accept(String id, ItemStack result, int width, List<Ingredient> inputs) {
        String mode = "sapphirelogic.viewer.shaped";
        if (width == 0) {
            mode = "sapphirelogic.viewer.shapeless";
            width = ViewerLayout.GRID_SIZE;
        }
        ViewerRecipe page = new ViewerRecipe(ViewerGroup.ALTERNATIVES, id, result, Component.translatable(mode));
        for (int slot = 0; slot < inputs.size(); slot = slot + 1) {
            Ingredient ingredient = inputs.get(slot);
            if (ingredient == null || ingredient.isEmpty()) {
                continue;
            }
            List<ItemStack> choices = ViewerPlatform.items(ingredient);
            if (choices.isEmpty()) {
                return;
            }
            String alternative = CircuitMaterials.alternative(ingredient);
            if (alternative != null) {
                choices.add(WorkbenchMenu.stack(alternative, 1));
            }
            page.add(slot % width, slot / width, choices);
        }
        if (vanilla.contains(id)) {
            pages.add(page);
        } else {
            pending.add(page);
        }
    }

    /** 全部候选登记后再用实际索引检查混用冲突，避免先登记的配方占优 */
    List<ViewerRecipe> finish(RecipeIndex<?> index) {
        for (ViewerRecipe page : pending) {
            List<ItemStack> grid = new ArrayList<>();
            int size = ViewerLayout.GRID_SIZE;
            for (int slot = 0; slot < size * size; slot = slot + 1) {
                grid.add(ItemStack.EMPTY);
            }
            for (ViewerRecipe.Input input : page.inputs) {
                int slot = input.column + input.row * size;
                ItemStack sample = input.choices.get(input.choices.size() - 1);
                grid.set(slot, sample);
            }
            if (index.find(grid, size, size).isPresent()) {
                pages.add(page);
            }
        }
        return pages;
    }
}
