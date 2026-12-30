package dev.sapphirelogic.tools.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/** 装配台和读带机共用原版背包与快捷栏的排列顺序 */
public abstract class InventoryMenu extends AbstractContainerMenu {
    /** 子类添加机器自己的槽位，之后再放玩家背包 */
    protected InventoryMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    /** 新版可以直接使用原版的玩家背包布局 */
    protected void addPlayerSlots(Inventory inventory, int left, int top) {
        addStandardInventorySlots(inventory, left, top);
    }
}
