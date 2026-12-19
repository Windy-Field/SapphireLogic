package dev.sapphirelogic.content.workbench;

import dev.sapphirelogic.content.block.AssemblyBenchBlocks;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import dev.sapphirelogic.tools.workbench.WorkbenchScreen;
import dev.sapphirelogic.tools.workbench.WorkbenchView;
import dev.sapphirelogic.tools.workbench.GateScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 蓝晶装配台把共享的槽位界面和逻辑门编辑区组合在一起 */
public final class AssemblyView implements WorkbenchView {
    /** 菜单与方块共用一个注册名 */
    @Override
    public String id() {
        return AssemblyBenchBlocks.ID;
    }

    /** 给每位打开工作台的玩家创建独立的测试开关 */
    @Override
    public WorkbenchScreen create(WorkbenchMenu menu, Inventory inventory, Component title) {
        return new GateScreen(menu, inventory, title);
    }
}
