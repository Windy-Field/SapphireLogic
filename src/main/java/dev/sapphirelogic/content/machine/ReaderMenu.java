package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.machine.Transport;
import dev.sapphirelogic.tools.menu.MachineMenu;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 前八个按钮分别对应纸带上的孔，其他按钮只负责播放和速度 */
public final class ReaderMenu extends MachineMenu {
    public static final int PLAY = TapeCode.LENGTH;
    public static final int STEP = PLAY + 1;
    public static final int RESET = STEP + 1;
    public static final int SPEED = RESET + 1;
    public static final int PAPER_X = 15;
    public static final int PAPER_Y = 39;
    public static final int INVENTORY_X = 24;
    public static final int INVENTORY_Y = 111;

    private final Container machine;
    private final ContainerData data;

    /** 客户端等待服务端将槽位和时钟同步过来 */
    public ReaderMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new Transport());
    }

    /** 服务端菜单直接读写当前机器的物品 */
    ReaderMenu(int id, Inventory inventory, Container machine, ContainerData data) {
        super(ReaderModule.MENU, id, inventory);
        this.machine = machine;
        this.data = data;
        addSlot(new TapeSlot(machine));
        addPlayerSlots(inventory, INVENTORY_X, INVENTORY_Y);
        addDataSlots(data);
    }

    /** 读取当前纸带的八个孔 */
    public int code() {
        return TapeCode.read(machine.getItem(0));
    }

    /** 空槽不能打孔 */
    public boolean loaded() {
        return !machine.getItem(0).isEmpty();
    }

    /** 只有成品纸带能播放 */
    public boolean ready() {
        return machine.getItem(0).is(ReaderModule.STRIP);
    }

    /** 读取当前播放方式 */
    public int mode() {
        return data.get(Transport.MODE);
    }

    /** 显示当前读头的位置 */
    public int head() {
        return data.get(Transport.HEAD);
    }

    /** 按游戏刻显示当前速度 */
    public int period() {
        return Transport.period(data.get(Transport.SPEED));
    }

    /** 从当前窗口找到真实读带机，再把本次操作和操作者一起交给它 */
    @Override
    protected boolean press(Player player, int action) {
        if (!(machine instanceof ReaderEntity reader)) {
            return false;
        }
        return reader.press(action, player);
    }

    /** 同坐标换了一台读带机也需要重新打开窗口 */
    @Override
    protected boolean inReach(Player player) {
        return machine.stillValid(player);
    }

    /** 客户端和服务端都限制纸带槽的物品和数量 */
    private static final class TapeSlot extends Slot {
        /** 使用界面共用的纸带槽坐标 */
        private TapeSlot(Container container) {
            super(container, 0, PAPER_X, PAPER_Y, Section.INPUT);
        }

        /** 只接收专用纸带或没有附加数据的空白材料 */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return ReaderEntity.accepts(stack);
        }

        /** 不能一次转换整叠纸 */
        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
