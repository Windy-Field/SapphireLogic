package dev.sapphirelogic.tools.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

/** 装配台和读带机共用原版背包与快捷栏的排列顺序 */
public abstract class InventoryMenu extends AbstractContainerMenu {
    /** 子类添加机器自己的槽位，之后再放玩家背包 */
    protected InventoryMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    /** 旧版需要手动添加三个背包行和一行快捷栏 */
    protected void addPlayerSlots(Inventory inventory, int left, int top) {
        for (int row = 0; row < 3; row = row + 1) {
            int y = top + 18 * row;
            for (int column = 0; column < 9; column = column + 1) {
                int slot = 9 + row * 9 + column;
                addSlot(new Slot(inventory, slot, left + 18 * column, y));
            }
        }
        for (int column = 0; column < 9; column = column + 1) {
            int x = left + 18 * column;
            addSlot(new Slot(inventory, column, x, top + 58));
        }
    }
}
