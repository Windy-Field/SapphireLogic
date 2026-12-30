package dev.sapphirelogic.compat.emi;

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.sapphirelogic.tools.viewer.ViewerBook;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import dev.sapphirelogic.tools.viewer.ViewerTransfer;

import java.util.LinkedHashMap;
import java.util.Map;

/** 只有 EMI 调用插件入口时才加载它的接口 */
public final class SapphireEmi implements EmiPlugin {
    /** 注册分类和工作站，随后逐条添加当前世界可用的配方 */
    @Override
    public void register(EmiRegistry registry) {
        Map<ViewerGroup, EmiRecipeCategory> categories = new LinkedHashMap<>();
        for (ViewerGroup group : ViewerBook.groups()) {
            EmiStack station = EmiStack.of(group.workstation());
            EmiRecipeCategory category = new EmiRecipeCategory(ViewerPlatform.id(group.path), station);
            categories.put(group, category);
            registry.addCategory(category);
            registry.addWorkstation(category, station);
        }
        registry.addRecipeHandler(ViewerTransfer.menuType(), new EmiTransfer());
        for (ViewerRecipe page : ViewerBook.load()) {
            registry.addRecipe(new EmiPage(page, categories.get(page.group)));
        }
    }
}
