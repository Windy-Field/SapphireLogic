package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 加工设备共用的两格容器，手动操作和漏斗使用相同的取放规则 */
public abstract class BatchMachine extends MachineEntity implements WorldlyContainer, FeedPort {
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    private static final int[] FEED = {INPUT};
    private static final int[] COLLECT = {OUTPUT};
    private final NonNullList<ItemStack> slots = NonNullList.withSize(2, ItemStack.EMPTY);
    private final ProcessTable recipes;

    /** 从机型取得加工表，各台机器只保存自己的库存 */
    protected BatchMachine(BlockPos pos, BlockState state, ProcessTable recipes) {
        super(pos, state);
        this.recipes = recipes;
    }

    /** 原料改变时，子类清除上一批的计时或节拍 */
    protected abstract void resetWork();

    /** 点击时没有物品可取，由机型提示下一步操作 */
    protected abstract void describe(ServerLevel level, Player player);

    /** 从当前原料查找配方，空槽或标签冲突都不能加工 */
    protected final ProcessTable.Step recipe() {
        return recipes.find(slots.get(INPUT));
    }

    /** 完成时再核对库存，确保原料与产物同时变更 */
    protected final void finish(ServerLevel level, ProcessTable.Step step) {
        if (recipe() != step || !roomFor(step)) {
            return;
        }
        slots.get(INPUT).shrink(1);
        ItemStack result = slots.get(OUTPUT);
        if (result.isEmpty()) {
            slots.set(OUTPUT, new ItemStack(step.result(), step.count()));
        } else {
            result.grow(step.count());
        }
        resetWork();
        sync(level);
    }

    /** 空手领取成品，潜行空手退料，无物可取时只提示当前情况 */
    @Override
    public void operate(ServerLevel level, Player player) {
        int slot = OUTPUT;
        if (player.isShiftKeyDown()) {
            slot = INPUT;
        }
        ItemStack stack = slots.get(slot);
        if (!stack.isEmpty()) {
            var taken = removeItem(slot, stack.getCount());
            player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
            return;
        }
        describe(level, player);
    }

    /** 机器允许的手持原料和漏斗原料完全一致 */
    @Override
    public boolean accepts(ItemStack stack) {
        return recipes.find(stack) != null;
    }

    /** 右键加入一件，背包不因满仓或原料不匹配而减少 */
    @Override
    public void insert(Player player, ItemStack stack) {
        ItemStack current = slots.get(INPUT);
        if (!canPlaceItem(INPUT, stack) || current.getCount() >= getMaxStackSize(stack)) {
            tell(player, "occupied");
            return;
        }
        if (current.isEmpty()) {
            slots.set(INPUT, stack.copyWithCount(1));
            resetWork();
        } else {
            current.grow(1);
        }
        stack.consume(1, player);
        setChanged();
    }

    /** 禁止叠放不同种类或带有特殊组件的产物 */
    protected final boolean roomFor(ProcessTable.Step step) {
        ItemStack result = slots.get(OUTPUT);
        if (result.isEmpty()) {
            return step.count() <= step.result().getDefaultMaxStackSize();
        }
        if (!result.is(step.result()) || result.getCount() + step.count() > result.getMaxStackSize()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(result, new ItemStack(step.result()));
    }

    /** 上方和侧面投料，底面只取成品 */
    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return COLLECT;
        }
        return FEED;
    }

    /** 不允许自动化管道给成品槽塞料 */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    /** 只能从机器底部抽取已经完成的产品 */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && slot == OUTPUT;
    }

    /** 只允许堆叠完全相同的原料 */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot != INPUT || !accepts(stack)) {
            return false;
        }
        var present = slots.get(INPUT);
        return present.isEmpty() || ItemStack.isSameItemSameComponents(present, stack);
    }

    /** 同时提供原料槽和成品槽 */
    @Override
    public int getContainerSize() {
        return slots.size();
    }

    /** 拆机时即使只剩下原料也要掉落 */
    @Override
    public boolean isEmpty() {
        return slots.get(INPUT).isEmpty() && slots.get(OUTPUT).isEmpty();
    }

    /** 供漏斗和原版容器系统读取当前物品 */
    @Override
    public ItemStack getItem(int slot) {
        return slots.get(slot);
    }

    /** 从指定槽位取出部分物品 */
    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(slots, slot, amount);
        if (!removed.isEmpty()) {
            if (slot == INPUT && slots.get(INPUT).isEmpty()) {
                resetWork();
            }
            setChanged();
        }
        return removed;
    }

    /** 整组移出时丢弃旧原料的计时 */
    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot == INPUT) {
            resetWork();
        }
        return ContainerHelper.takeItem(slots, slot);
    }

    /** 外部管道更换原料时从头计时 */
    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == INPUT && !ItemStack.isSameItemSameComponents(slots.get(INPUT), stack)) {
            resetWork();
        }
        stack.limitSize(getMaxStackSize(stack));
        slots.set(slot, stack);
        setChanged();
    }

    /** 原版与本机共同检查玩家距离 */
    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    /** 清空时同步清除旧的加工进度 */
    @Override
    public void clearContent() {
        slots.clear();
        resetWork();
        setChanged();
    }

    /** 两种机型沿用相同的原料槽和成品槽编号 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, slots);
    }

    /** 加载旧存档时保留两格物品，即使旧原料已经不能加工也允许取回 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        slots.clear();
        ContainerHelper.loadAllItems(input, slots);
        resetWork();
    }
}
