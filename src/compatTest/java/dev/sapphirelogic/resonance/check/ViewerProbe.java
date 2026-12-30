package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.workbench.GateScreen;
import net.fabricmc.loader.api.FabricLoader;

/** 各查看器用自己的注册表和填料接口，测试步骤保持一致 */
interface ViewerProbe {
    /** 每次启动只安装一款查看器，未安装时单独测试装配台 */
    static ViewerProbe active() {
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.isModLoaded("jei")) {
            return new JeiProbe();
        }
        if (loader.isModLoaded("roughlyenoughitems")) {
            return new ReiProbe();
        }
        if (loader.isModLoaded("emi")) {
            return new EmiProbe();
        }
        return null;
    }

    /** 用当前查看器的界面展示一个完整工作站 */
    void show(String group);

    /** 读取已经登记的分类，未加载完时返回零 */
    int count(String id);

    /** 通过查看器选择指定成品并预检或执行填料 */
    boolean transfer(GateScreen screen, String name, boolean execute);
}
