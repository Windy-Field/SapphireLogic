package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;

/** 两台客户端面对同一张装配台，服务端只发给各自恰好一份原料 */
final class PartyBench {
    static final String HOST_GATE = "not_gate";
    static final String GUEST_GATE = "xor_gate";
    private final ServerPlayer host;
    private final ServerPlayer guest;
    private final WorkbenchMenu hostMenu;
    private final WorkbenchMenu guestMenu;

    /** 用同一个方块提供两份窗口，非门和异或门需要的触点数量不同 */
    PartyBench(ServerPlayer host, ServerPlayer guest, BlockPos position) {
        this.host = host;
        this.guest = guest;
        var level = host.level();
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:assembly_bench"));
        level.setBlockAndUpdate(position, block.defaultBlockState());
        var provider = level.getBlockState(position).getMenuProvider(level, position);
        hostMenu = supply(host, provider, HOST_GATE);
        guestMenu = supply(guest, provider, GUEST_GATE);
    }

    /** 关窗时检查服务器背包，不能把客户端预测的取物动作直接视为成功 */
    boolean finished() {
        if (host.containerMenu != host.inventoryMenu || guest.containerMenu != guest.inventoryMenu) {
            return false;
        }
        return received(host, hostMenu, HOST_GATE, GUEST_GATE)
                && received(guest, guestMenu, GUEST_GATE, HOST_GATE);
    }

    /** 从正式配方取材料，放入玩家背包后由客户端请求填入自己的工作台 */
    private WorkbenchMenu supply(ServerPlayer player, MenuProvider provider, String name) {
        player.openMenu(provider);
        var menu = (WorkbenchMenu) player.containerMenu;
        int plan = menu.planIndex(name);
        for (int slot = 0; slot < menu.inputCount(); slot = slot + 1) {
            if (!player.addItem(menu.cost(plan, slot))) {
                throw new IllegalStateException("测试角色背包放不下原料 " + name);
            }
        }
        return menu;
    }

    /** 每人只应得到一个自己选中的门，也不能残留多发的材料 */
    private boolean received(ServerPlayer player, WorkbenchMenu menu, String own, String other) {
        var inventory = player.getInventory();
        if (inventory.countItem(WorkbenchMenu.stack(own, 1).getItem()) != 1) {
            return false;
        }
        for (int slot = 0; slot < menu.inputCount(); slot = slot + 1) {
            if (inventory.countItem(menu.cost(slot).getItem()) != 0) {
                throw new IllegalStateException("装配后退回了多余的原料 " + own);
            }
        }
        if (inventory.countItem(WorkbenchMenu.stack(other, 1).getItem()) != 0) {
            throw new IllegalStateException("背包里出现了队友的成品 " + other);
        }
        return true;
    }
}
