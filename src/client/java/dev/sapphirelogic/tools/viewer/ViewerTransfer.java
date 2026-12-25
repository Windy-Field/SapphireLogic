package dev.sapphirelogic.tools.viewer;

import dev.sapphirelogic.tools.workbench.WorkbenchBlock;
import dev.sapphirelogic.tools.workbench.WorkbenchFill;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;

/** 三个查看器只负责提供目标成品，实际选门和补料统一走原版菜单按钮 */
public final class ViewerTransfer {
    /** 从装配台本身取得注册过的菜单，避免把填料按钮放到普通工作台 */
    public static MenuType<WorkbenchMenu> menuType() {
        BlockItem item = (BlockItem) ViewerGroup.ASSEMBLY.workstation().getItem();
        WorkbenchBlock bench = (WorkbenchBlock) item.getBlock();
        return bench.menuType;
    }

    /** 返回无法补料的原因。只检查时不发包，真正点击时也不直接改客户端物品 */
    public static Component request(WorkbenchMenu menu, ViewerRecipe recipe, boolean execute) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.gameMode == null || menu.getType() != menuType()
                || recipe.group != ViewerGroup.ASSEMBLY) {
            return Component.translatable("sapphirelogic.fill.invalid");
        }
        int plan = menu.planIndex(recipe.name);
        WorkbenchFill fill = new WorkbenchFill(menu, plan, game.player);
        if (fill.problem() != null) {
            return fill.problem();
        }
        if (execute) {
            game.gameMode.handleInventoryButtonClick(menu.containerId, menu.fillButton(plan));
        }
        return null;
    }
}
