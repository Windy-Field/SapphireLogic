package dev.sapphirelogic.compat.jei;

import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import dev.sapphirelogic.tools.viewer.ViewerTransfer;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

import java.util.Optional;

/** 只处理蓝晶装配台的 JEI 加号，普通工作台保留原来的填料方式 */
final class JeiTransfer implements IRecipeTransferHandler<WorkbenchMenu, ViewerRecipe> {
    private final RecipeType<ViewerRecipe> type;
    private final IRecipeTransferHandlerHelper errors;

    /** 复用展示分类和 JEI 自带的错误提示 */
    JeiTransfer(RecipeType<ViewerRecipe> type, IRecipeTransferHandlerHelper errors) {
        this.type = type;
        this.errors = errors;
    }

    /** JEI 预检查只显示缺料原因，真正点击后才发送一次请求 */
    @Override
    public IRecipeTransferError transferRecipe(WorkbenchMenu menu, ViewerRecipe page, IRecipeSlotsView slots,
                                               Player player, boolean maximum, boolean execute) {
        Component problem = ViewerTransfer.request(menu, page, execute);
        if (problem != null) {
            return errors.createUserErrorWithTooltip(problem);
        }
        return null;
    }

    /** 旧版按菜单类查找处理器 */
    @Override
    public Class<WorkbenchMenu> getContainerClass() {
        return WorkbenchMenu.class;
    }

    /** 1.18.2 的 JEI 同时检查配方类 */
    public Class<ViewerRecipe> getRecipeClass() {
        return ViewerRecipe.class;
    }

    /** 新版还会检查菜单的注册类型 */
    public Optional<MenuType<WorkbenchMenu>> getMenuType() {
        return Optional.of(ViewerTransfer.menuType());
    }

    /** 使用本次注册的蓝晶装配分类 */
    public RecipeType<ViewerRecipe> getRecipeType() {
        return type;
    }
}
