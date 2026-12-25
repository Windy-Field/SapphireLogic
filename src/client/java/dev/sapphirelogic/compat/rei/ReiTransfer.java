package dev.sapphirelogic.compat.rei;

import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerTransfer;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import net.minecraft.network.chat.Component;

/** REI 只有在玩家打开装配台并查看装配配方时才接管加号 */
final class ReiTransfer implements TransferHandler {
    /** 先判断当前菜单和配方是否属于蓝晶装配台 */
    @Override
    public ApplicabilityResult checkApplicable(Context context) {
        if (accepts(context)) {
            return ApplicabilityResult.createApplicable();
        }
        return ApplicabilityResult.createNotApplicable();
    }

    /** 查询提示和实际点击使用同一份材料检查 */
    @Override
    public Result handle(Context context) {
        if (!accepts(context)) {
            return Result.createNotApplicable();
        }
        ReiPage display = (ReiPage) context.getDisplay();
        WorkbenchMenu menu = (WorkbenchMenu) context.getMenu();
        Component problem = ViewerTransfer.request(menu, display.page, context.isActuallyCrafting());
        if (problem != null) {
            return Result.createFailed(problem).blocksFurtherHandling();
        }
        return Result.createSuccessful();
    }

    /** 不干预其他插件的配方，也不接管蓝晶替代合成 */
    private boolean accepts(Context context) {
        if (!(context.getDisplay() instanceof ReiPage) || context.getContainerScreen() == null) {
            return false;
        }
        ReiPage display = (ReiPage) context.getDisplay();
        if (display.page.group != ViewerGroup.ASSEMBLY || !(context.getMenu() instanceof WorkbenchMenu)) {
            return false;
        }
        return context.getMenu().getType() == ViewerTransfer.menuType();
    }
}
