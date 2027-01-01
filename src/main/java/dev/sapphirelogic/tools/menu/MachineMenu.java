package dev.sapphirelogic.tools.menu;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 机器可以共用，每次打开的窗口只属于一个背包。按钮和快速移物共用同一套校验 */
public abstract class MachineMenu extends InventoryMenu {
    private final Player owner;
    private final Level openedIn;
    private int machineSlots;

    /** 保存打开窗口的玩家对象，重生或重连后即使编号相同也不能继续使用旧窗口 */
    protected MachineMenu(MenuType<?> type, int id, Inventory inventory) {
        super(type, id);
        Player player = inventory.player;
        owner = player;
        openedIn = player.level();
    }

    /** 具体机器检查原方块是否还在、玩家是否仍能摸到 */
    protected abstract boolean inReach(Player player);

    /** 客户端只提供按钮编号，具体操作交由服务器上的机器决定 */
    protected abstract boolean press(Player player, int action);

    /** 默认允许放入所有机器槽，有成品槽的菜单只返回原料槽数 */
    public int inputCount() {
        return machineSlots;
    }

    /** 机器槽排在前面，记住第一个背包槽，再按不同游戏版本安排背包 */
    @Override
    protected final void addPlayerSlots(Inventory inventory, int left, int top) {
        if (inventory.player != owner) {
            throw new IllegalArgumentException("窗口与背包不属于同一玩家");
        }
        machineSlots = slots.size();
        super.addPlayerSlots(inventory, left, top);
    }

    /** 旁观者可以查看，不能通过按钮或快速移动修改机器 */
    @Override
    public final boolean stillValid(Player player) {
        return player == owner && player.level() == openedIn && player.isAlive()
                && !player.isRemoved() && inReach(player);
    }

    /** 处理成功后立即把变化回传给当前窗口，其他查看者由原版逐个同步 */
    @Override
    public final boolean clickMenuButton(Player player, int action) {
        if (!(player instanceof ServerPlayer) || !canChange(player) || !press(player, action)) {
            return false;
        }
        broadcastChanges();
        return true;
    }

    /** 机器里的物品可以取到背包，背包里的物品只能进入原料槽 */
    @Override
    public final ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !canChange(player)) {
            return ItemStack.EMPTY;
        }
        Slot source = getSlot(index);
        ItemStack stack = source.getItem();
        if (stack.isEmpty() || !source.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack original = stack.copy();
        boolean moved;
        if (index < machineSlots) {
            moved = moveItemStackTo(stack, machineSlots, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, inputCount(), false);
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
        return original;
    }

    /** 关窗回收无需玩家继续站在机器旁，但只能交回原来的玩家 */
    protected final boolean owns(Player player) {
        return owner == player;
    }

    /** 窗口编号可以在不同连接上重复，所以必须核对当前菜单对象 */
    private boolean canChange(Player player) {
        return player.containerMenu == this && !player.isSpectator() && stillValid(player);
    }
}
