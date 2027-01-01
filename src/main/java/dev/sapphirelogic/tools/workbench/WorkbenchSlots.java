package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.tools.menu.MachineMenu;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 让工作台装配逻辑与版本相关的背包布局、槽位构造方法分开维护 */
abstract class WorkbenchSlots extends MachineMenu {
    private boolean diagramOpen;

    /** 客户端切换视图时只改变工作区槽位的显示，不改动玩家背包 */
    public void showDiagram(boolean open) {
        diagramOpen = open;
    }

    /** 初始化原版容器，实际槽位由工作台按配方数量配置 */
    protected WorkbenchSlots(MenuType<?> type, int id, Inventory inventory) {
        super(type, id, inventory);
    }

    /** 背包左上角与工作台背景对齐 */
    protected void addPlayerSlots(Inventory inventory) {
        addPlayerSlots(inventory, BenchLayout.INVENTORY_X, BenchLayout.INVENTORY_Y);
    }

    /** 每个原料槽只接受配方指定的材料 */
    protected final class MaterialSlot extends Slot {
        private final Item material;

        /** 保存原料类型，位置与左侧背景对齐 */
        MaterialSlot(SimpleContainer inventory, int index, int top, Item material) {
            super(inventory, index, BenchLayout.INPUT_X, top, Section.INPUT);
            this.material = material;
        }

        /** 看大图时隐藏槽位并关闭鼠标交互，槽内物品仍由菜单保管 */
        @Override
        public boolean isActive() {
            return !diagramOpen;
        }

        /** 普通点击和快速移动使用相同的放入限制 */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(material);
        }
    }

    /** 成品槽只允许拿取已装好的物品 */
    protected final class ProductSlot extends Slot {
        /** 把成品放在界面右侧 */
        ProductSlot(SimpleContainer inventory, int index) {
            super(inventory, index, BenchLayout.RESULT_X, BenchLayout.RESULT_Y, Section.RESULT);
        }

        /** 看大图时隐藏槽位并关闭鼠标交互，槽内物品仍由菜单保管 */
        @Override
        public boolean isActive() {
            return !diagramOpen;
        }

        /** 禁止手动塞入物品 */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
