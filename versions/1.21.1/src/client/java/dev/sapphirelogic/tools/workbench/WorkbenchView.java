package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.resources.ResourceLocation;

import java.util.ServiceLoader;

/** 每种工作台提供自己的界面工厂，服务端不会加载这些客户端类 */
public interface WorkbenchView extends MenuScreens.ScreenConstructor<WorkbenchMenu, WorkbenchScreen> {
    /** 返回与工作台方块相同的注册名 */
    String id();

    /** 使用构建时生成的索引登记所有工作台界面 */
    static void registerAll() {
        ClassLoader loader = WorkbenchView.class.getClassLoader();
        for (WorkbenchView view : ServiceLoader.load(WorkbenchView.class, loader)) {
            ResourceLocation name = ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, view.id());
            MenuType<WorkbenchMenu> type = findMenu(name);
            MenuScreens.register(type, view);
        }
    }

    /** 工作台和菜单用同一注册名，旧版的菜单表只保存通配类型 */
    @SuppressWarnings("unchecked")
    private static MenuType<WorkbenchMenu> findMenu(ResourceLocation name) {
        MenuType<?> menu = BuiltInRegistries.MENU.get(name);
        if (menu == null) {
            throw new IllegalStateException("缺少工作台菜单 " + name);
        }
        return (MenuType<WorkbenchMenu>) menu;
    }
}
