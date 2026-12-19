package dev.sapphirelogic.compat.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.sapphirelogic.SapphireLogicClient;
import net.minecraft.client.gui.screens.Screen;

/** 只有安装 Mod Menu 的客户端会加载这个入口，公共代码不引用第三方界面类 */
public final class SapphireLogicMenu implements ModMenuApi, ConfigScreenFactory<Screen> {
    /** 【接口固定】向 Mod Menu 提供创建配置页的工厂 */
    @Override
    public ConfigScreenFactory<Screen> getModConfigScreenFactory() {
        return this;
    }

    /** 记住玩家从哪个界面进入，关闭设置后回到原来的页面 */
    @Override
    public Screen create(Screen parent) {
        return SapphireLogicClient.configScreen(parent);
    }
}
