package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.machine.Transport;
import dev.sapphirelogic.tools.menu.InventoryMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 前八个按钮分别对应纸带上的孔，其他按钮只负责播放和速度 */
public final class ReaderMenu extends InventoryMenu {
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
        super(ReaderModule.MENU, id);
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

    /** 每次操作都校验当前窗口和实际方块，拒绝旁观者或远程操作 */
    @Override
    public boolean clickMenuButton(Player player, int action) {
        if (!(player instanceof ServerPlayer) || player.containerMenu != this || player.isSpectator()) {
            return false;
        }
        if (!stillValid(player) || !(machine instanceof ReaderEntity reader)) {
            return false;
        }
        if (!reader.press(action)) {
            return false;
        }
        broadcastChanges();
        return true;
    }

    /** 走远或机器被拆除时结束操作 */
    @Override
    public boolean stillValid(Player player) {
        return machine.stillValid(player);
    }

    /** Shift 点击时只在玩家背包和机器的单格槽之间移动 */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) {
            return ItemStack.EMPTY;
        }
        Slot source = getSlot(index);
        ItemStack stack = source.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack before = stack.copy();
        boolean moved;
        if (index == 0) {
            moved = moveItemStackTo(stack, 1, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, 1, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            source.setByPlayer(ItemStack.EMPTY);
        } else {
            source.setChanged();
        }
        source.onTake(player, stack);
        return before;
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
