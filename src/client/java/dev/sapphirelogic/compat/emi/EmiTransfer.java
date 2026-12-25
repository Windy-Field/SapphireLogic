package dev.sapphirelogic.compat.emi;

import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerTransfer;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** EMI 只负责请求备料，装配按钮仍由玩家操作 */
class EmiTransfer implements EmiRecipeHandler<WorkbenchMenu> {
    /** 识别该插件的装配页面，忽略替代合成和其他模组的配方 */
    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe instanceof EmiPage && ((EmiPage) recipe).page.group == ViewerGroup.ASSEMBLY;
    }

    /** 已放入的原料和背包都计入可用库存，排除成品槽 */
    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<WorkbenchMenu> screen) {
        WorkbenchMenu menu = screen.getMenu();
        List<EmiStack> available = new ArrayList<>();
        for (int slot = 0; slot < menu.slots.size(); slot = slot + 1) {
            ItemStack item = menu.getSlot(slot).getItem();
            if (slot != menu.inputCount() && !item.isEmpty()) {
                available.add(EmiStack.of(item.copy()));
            }
        }
        return new EmiPlayerInventory(available);
    }

    /** 检查按钮是否可以点击，不移动任何材料 */
    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<WorkbenchMenu> context) {
        return supportsRecipe(recipe) && request(recipe, context, false) == null;
    }

    /** 即使请求批量制作也只补齐一份，避免替玩家领取成品 */
    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<WorkbenchMenu> context) {
        return supportsRecipe(recipe) && request(recipe, context, true) == null;
    }

    /** 向玩家说明缺少的材料或被锁定的成品槽 */
    @Override
    public List<ClientTooltipComponent> getTooltip(EmiRecipe recipe, EmiCraftContext<WorkbenchMenu> context) {
        if (!supportsRecipe(recipe)) {
            return List.of();
        }
        Component problem = request(recipe, context, false);
        if (problem == null) {
            return List.of();
        }
        return List.of(ClientTooltipComponent.create(problem.getVisualOrderText()));
    }

    /** 将 EMI 的上下文转换为通用的装配请求 */
    private Component request(EmiRecipe recipe, EmiCraftContext<WorkbenchMenu> context, boolean execute) {
        EmiPage display = (EmiPage) recipe;
        return ViewerTransfer.request(context.getScreenHandler(), display.page, execute);
    }
}
