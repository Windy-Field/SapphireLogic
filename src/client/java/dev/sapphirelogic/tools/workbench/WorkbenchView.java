package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

import java.util.ServiceLoader;

/** 每种工作台提供自己的界面工厂，服务端不会加载这些客户端类 */
public interface WorkbenchView extends MenuScreens.ScreenConstructor<WorkbenchMenu, WorkbenchScreen> {
    /** 返回与工作台方块相同的注册名 */
    String id();

    /** 使用构建时生成的索引登记所有工作台界面 */
    static void registerAll() {
        ClassLoader loader = WorkbenchView.class.getClassLoader();
        for (WorkbenchView view : ServiceLoader.load(WorkbenchView.class, loader)) {
            Identifier name = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, view.id());
            Registry.register(BuiltInClientRegistries.MENU_SCREEN, name, view);
        }
    }
}
