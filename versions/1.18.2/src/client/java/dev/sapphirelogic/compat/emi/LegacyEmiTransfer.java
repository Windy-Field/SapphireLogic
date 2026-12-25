package dev.sapphirelogic.compat.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.client.Minecraft;

/** 1.18.2 使用的 EMI 0.7 不会自动退回容器界面 */
final class LegacyEmiTransfer extends EmiTransfer {
    /** 只在补料请求通过后返回原来的装配台，缺料时保留配方页 */
    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<WorkbenchMenu> context) {
        if (!super.craft(recipe, context)) {
            return false;
        }
        Minecraft game = Minecraft.getInstance();
        if (game.screen != context.getScreen()) {
            game.setScreen(context.getScreen());
        }
        return true;
    }
}
