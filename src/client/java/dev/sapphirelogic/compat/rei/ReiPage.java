package dev.sapphirelogic.compat.rei;

import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 让 REI 能从每一种材料和最终成品查询到该页 */
final class ReiPage extends BasicDisplay {
    final ViewerRecipe page;

    /** 每条展示使用独立 ID，避免覆盖原配方 */
    ReiPage(ViewerRecipe page) {
        super(ingredients(page), List.of(EntryIngredients.of(page.output)), Optional.of(ViewerPlatform.id(page.path)));
        this.page = page;
    }

    /** 对应本页所属的工作站 */
    @Override
    public CategoryIdentifier<ReiPage> getCategoryIdentifier() {
        return CategoryIdentifier.of(ViewerPlatform.id(page.group.path));
    }

    /** 页面在客户端生成，无需传输 REI 的显示对象 */
    public DisplaySerializer<ReiPage> getSerializer() {
        return null;
    }

    /** 合并每格的所有可选物品 */
    private static List<EntryIngredient> ingredients(ViewerRecipe page) {
        List<EntryIngredient> result = new ArrayList<>();
        for (ViewerRecipe.Input input : page.inputs) {
            result.add(EntryIngredients.ofItemStacks(input.choices));
        }
        return result;
    }
}
