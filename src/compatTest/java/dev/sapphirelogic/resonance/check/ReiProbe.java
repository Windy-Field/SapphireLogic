package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.workbench.GateScreen;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;

import java.util.List;

/** 直接查询 REI 的分类和填料注册表 */
final class ReiProbe implements ViewerProbe {
    /** 用 REI 自带的分类查询打开配方页 */
    @Override
    public void show(String group) {
        var search = ViewSearchBuilder.builder();
        search.addCategory(CategoryIdentifier.of(ViewerPlatform.id(group)));
        if (!search.open()) {
            throw new IllegalStateException("REI 无法打开分类 " + group);
        }
    }

    /** 查看器还没有载入这个分类时，返回空表 */
    private List<Display> pages(String name) {
        CategoryIdentifier<Display> key = CategoryIdentifier.of(ViewerPlatform.id(name));
        var registry = DisplayRegistry.getInstance();
        return registry.getAll().getOrDefault(key, List.of());
    }

    /** 统计已经登记的配方数量 */
    @Override
    public int count(String id) {
        return pages(id).size();
    }

    /** 只检查本模组登记的处理器，不能把其他插件的成功当作通过 */
    @Override
    public boolean transfer(GateScreen screen, String name, boolean execute) {
        for (Display page : pages("assembly")) {
            String id = page.getDisplayLocation().orElseThrow().toString();
            if (!id.endsWith("/assembly/" + name)) {
                continue;
            }
            var context = TransferHandler.Context.create(execute, false, screen, page);
            for (TransferHandler handler : TransferHandlerRegistry.getInstance()) {
                if (handler.getClass().getName().endsWith(".ReiTransfer")) {
                    if (!handler.checkApplicable(context).isApplicable()) {
                        throw new IllegalStateException("REI 没有识别装配台");
                    }
                    return handler.handle(context).isSuccessful();
                }
            }
        }
        throw new IllegalStateException("REI 缺少配方 " + name);
    }
}
