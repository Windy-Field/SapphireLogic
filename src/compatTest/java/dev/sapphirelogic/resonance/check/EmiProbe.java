package dev.sapphirelogic.resonance.check;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.registry.EmiRecipeFiller;
import dev.sapphirelogic.tools.workbench.GateScreen;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;

/** 核对 EMI 搜索索引及加号实际选中的处理器 */
final class EmiProbe implements ViewerProbe {
    /** 从已完成索引的配方取得分类实例，避免另建同名分类 */
    @Override
    public void show(String group) {
        for (var category : EmiApi.getRecipeManager().getCategories()) {
            if (category.getId().toString().equals("sapphirelogic:" + group)) {
                EmiApi.displayRecipeCategory(category);
                return;
            }
        }
        throw new IllegalStateException("EMI 没有找到分类 " + group);
    }

    /** 分类 ID 与正式安装包的命名空间一致 */
    @Override
    public int count(String id) {
        int total = 0;
        for (EmiRecipe page : EmiApi.getRecipeManager().getRecipes()) {
            var category = page.getCategory().getId();
            if (category.toString().equals("sapphirelogic:" + id)) {
                total = total + 1;
            }
        }
        return total;
    }

    /** 预检查不发送请求，执行时走 EMI 自带的填料按钮 */
    @Override
    public boolean transfer(GateScreen screen, String name, boolean execute) {
        for (EmiRecipe recipe : EmiApi.getRecipeManager().getRecipes()) {
            if (recipe.getId() == null || !recipe.getId().toString().endsWith("/assembly/" + name)) {
                continue;
            }
            EmiRecipeHandler<WorkbenchMenu> handler = EmiRecipeFiller.getFirstValidHandler(recipe, screen);
            if (handler == null) {
                throw new IllegalStateException("EMI 没有找到装配台处理器");
            }
            var action = EmiCraftContext.Type.FILL_BUTTON;
            if (!execute) {
                var inventory = handler.getInventory(screen);
                var context = new EmiCraftContext<WorkbenchMenu>(screen, inventory, action);
                return handler.canCraft(recipe, context);
            }
            return EmiRecipeFiller.performFill(recipe, screen, action, EmiCraftContext.Destination.NONE, 1);
        }
        throw new IllegalStateException("EMI 缺少配方 " + name);
    }
}
