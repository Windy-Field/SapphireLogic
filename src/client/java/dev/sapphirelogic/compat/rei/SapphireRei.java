package dev.sapphirelogic.compat.rei;

import dev.sapphirelogic.tools.viewer.ViewerBook;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;

/** REI 只在客户端加载本插件，工作站可直接跳转到对应分类 */
public final class SapphireRei implements REIClientPlugin {
    /** 注册装配台和替代合成两个独立分类 */
    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (ViewerGroup group : ViewerGroup.values()) {
            ReiCategory category = new ReiCategory(group);
            registry.add(category);
            registry.addWorkstations(category.getCategoryIdentifier(), EntryStacks.of(group.workstation()));
        }
    }

    /** 注册装配台填料入口 */
    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new ReiTransfer());
    }

    /** 每次重载直接向当前 REI 注册表提交页面 */
    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (ViewerRecipe page : ViewerBook.load()) {
            registry.add(new ReiPage(page));
        }
    }
}
