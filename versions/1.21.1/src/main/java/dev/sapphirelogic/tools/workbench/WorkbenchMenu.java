package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** 工作台的共享容器，负责物品转移和服务端装配，不依赖客户端画面 */
public final class WorkbenchMenu extends AbstractContainerMenu {
    public static final int ASSEMBLE = 0;
    public static final int SELECT = 1;
    private static final float SOUND_VOLUME = 0.4F;
    private static final float SOUND_PITCH = 1.2F;
    private final WorkbenchBlock bench;
    private final ContainerLevelAccess access;
    private final SimpleContainer contents;
    private final DataSlot selected = DataSlot.standalone();
    private final DataSlot fillRevision = DataSlot.standalone();
    private final List<List<ItemStack>> costs = new ArrayList<>();
    private final List<ItemStack> products = new ArrayList<>();
    private final int outputIndex;

    /** 根据当前工作台的配方创建原料槽、成品槽和标准玩家背包 */
    WorkbenchMenu(WorkbenchBlock bench, int id, Inventory inventory, ContainerLevelAccess access) {
        super(bench.menuType, id);
        this.bench = bench;
        this.access = access;
        for (WorkbenchPlan plan : bench.plans) {
            prepare(plan);
        }
        selected.set(bench.initial);
        addDataSlot(selected);
        addDataSlot(fillRevision);
        outputIndex = costs.getFirst().size();
        contents = new SimpleContainer(outputIndex + 1);
        for (int index = 0; index < outputIndex; index = index + 1) {
            ItemStack cost = requiredMaterial(index);
            int top = BenchLayout.inputY(index, outputIndex);
            addSlot(new MaterialSlot(contents, index, top, cost.getItem()));
        }
        addSlot(new ProductSlot(contents, outputIndex));
        addPlayerSlots(inventory);
    }

    /** 旧版需要手动添加三个背包行和一行快捷栏 */
    private void addPlayerSlots(Inventory inventory) {
        for (int row = 0; row < 3; row = row + 1) {
            int y = BenchLayout.INVENTORY_Y + 18 * row;
            for (int column = 0; column < 9; column = column + 1) {
                int slot = 9 + row * 9 + column;
                addSlot(new Slot(inventory, slot, BenchLayout.INVENTORY_X + 18 * column, y));
            }
        }
        for (int column = 0; column < 9; column = column + 1) {
            int x = BenchLayout.INVENTORY_X + 18 * column;
            addSlot(new Slot(inventory, column, x, BenchLayout.INVENTORY_Y + 58));
        }
    }

    /** 服务器同步当前选择，每位玩家的工作台互相独立 */
    public int selection() {
        return selected.get();
    }

    /** 翻页范围由本次装配台实际加载的配方决定 */
    public int planCount() {
        return bench.plans.size();
    }

    /** 供预览读取正在制作的配方 */
    public WorkbenchPlan plan() {
        return bench.plans.get(selection());
    }

    /** 先取走成品再改配方，避免右侧名称与实际物品不同 */
    public boolean canSelect() {
        return contents.getItem(outputIndex).isEmpty();
    }

    /** 原料槽的数量也就是成品槽的下标 */
    public int inputCount() {
        return outputIndex;
    }

    /** 给客户端提供独立的材料示例，避免预览改动真实物品 */
    public ItemStack cost(int index) {
        return cost(selection(), index);
    }

    /** 查看目标配方的数量，无须为了预览先切换服务器的选择 */
    public ItemStack cost(int plan, int index) {
        return costs.get(plan).get(index).copy();
    }

    /** 从本工作台的实际清单找出成品，备用编码优先使用第一个 */
    public int planIndex(String result) {
        for (int index = 0; index < planCount(); index = index + 1) {
            if (bench.plans.get(index).result.equals(result)) {
                return index;
            }
        }
        return -1;
    }

    /** 选择配方的按钮排在前面，补料按钮紧随其后 */
    public int fillButton(int index) {
        return SELECT + planCount() + index;
    }

    /** 即使重复选择同一种门，也能通知界面从真值表返回预览 */
    public int fillRevision() {
        return fillRevision.get();
    }

    /** 只合并相同物品和相同附加数据，保护改名或带特殊属性的材料 */
    static boolean canStack(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }

    /** 成品预览只有图像，点击装配成功后才会放入真正的成品 */
    public ItemStack preview() {
        return products.get(selection()).copy();
    }

    /** 逐格检查物品类型和数量，供按钮状态和服务端共用 */
    public boolean hasMaterial(int index) {
        ItemStack supplied = contents.getItem(index);
        ItemStack cost = requiredMaterial(index);
        return supplied.is(cost.getItem()) && supplied.getCount() >= cost.getCount();
    }

    /** 原料足够且输出槽能放下成品时才允许装配 */
    public boolean canAssemble() {
        for (int index = 0; index < outputIndex; index = index + 1) {
            if (!hasMaterial(index)) {
                return false;
            }
        }
        ItemStack output = contents.getItem(outputIndex);
        if (output.isEmpty()) {
            return true;
        }
        ItemStack product = products.get(selection());
        if (!canStack(output, product)) {
            return false;
        }
        return output.getCount() < getSlot(outputIndex).getMaxStackSize(product);
    }

    /** 服务端只接收按钮编号，产物、消耗数量和工作台距离全部重新核对 */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (!(player instanceof ServerPlayer) || player.containerMenu != this) {
            return false;
        }
        if (player.isSpectator() || !stillValid(player)) {
            return false;
        }
        if (buttonId >= fillButton(0)) {
            int target = buttonId - fillButton(0);
            WorkbenchFill fill = new WorkbenchFill(this, target, player);
            if (!fill.apply(this)) {
                return false;
            }
            selected.set(target);
            fillRevision.set(fillRevision.get() + 1);
            broadcastChanges();
            return true;
        }
        if (buttonId >= SELECT) {
            int index = buttonId - SELECT;
            if (!canSelect() || index >= bench.plans.size()) {
                return false;
            }
            selected.set(index);
            broadcastChanges();
            return true;
        }
        if (buttonId != ASSEMBLE || !canAssemble()) {
            return false;
        }
        for (int index = 0; index < outputIndex; index = index + 1) {
            ItemStack required = requiredMaterial(index);
            contents.removeItem(index, required.getCount());
        }
        ItemStack output = contents.getItem(outputIndex);
        if (output.isEmpty()) {
            contents.setItem(outputIndex, preview());
        } else {
            output.grow(1);
            contents.setChanged();
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE,
                SoundSource.BLOCKS, SOUND_VOLUME, SOUND_PITCH);
        return true;
    }

    /** 沿用原版工作台的距离和方块检查 */
    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, bench);
    }

    /** Shift 点击时，玩家背包只向原料区域移动物品 */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot source = getSlot(index);
        ItemStack stack = source.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = stack.copy();
        boolean moved;
        if (index <= outputIndex) {
            moved = moveItemStackTo(stack, outputIndex + 1, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, outputIndex, false);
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

    /** 关闭时返还原料和未领取的成品，背包放不下时由原版处理掉落 */
    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) {
            clearContainer(player, contents);
        }
    }

    /** 菜单内部只读材料样本，界面需要副本时由 cost 提供 */
    private ItemStack requiredMaterial(int index) {
        List<ItemStack> required = costs.get(selection());
        return required.get(index);
    }

    /** 创建配方的物品样本，只有明确配置过属性的成品才写入方块状态 */
    private void prepare(WorkbenchPlan plan) {
        List<ItemStack> required = new ArrayList<>();
        for (WorkbenchPlan.Material material : plan.materials()) {
            required.add(stack(material.item, material.count));
        }
        costs.add(required);
        products.add(product(plan));
    }

    /** 菜单和配方查看器共用成品及其放置属性 */
    public static ItemStack product(WorkbenchPlan plan) {
        ItemStack product = stack(plan.result, 1);
        if (!plan.blockProperties().isEmpty()) {
            BlockItemStateProperties properties = new BlockItemStateProperties(plan.blockProperties());
            product.set(DataComponents.BLOCK_STATE, properties);
        }
        return product;
    }

    /** 把本地名或完整 ID 解析成实际物品，拒绝无效 ID 和无法放入单格的需求量 */
    public static ItemStack stack(String name, int count) {
        ResourceLocation id;
        if (name.contains(":")) {
            id = ResourceLocation.parse(name);
        } else {
            id = ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, name);
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            throw new IllegalArgumentException("找不到工作台配方中的物品 " + id);
        }
        ItemStack stack = new ItemStack(item, count);
        if (stack.isEmpty() || count > stack.getMaxStackSize()) {
            throw new IllegalArgumentException("工作台配方中的数量无效 " + id);
        }
        return stack;
    }

    /** 每个原料槽只接受配方指定的材料 */
    private static final class MaterialSlot extends Slot {
        private final Item material;

        /** 保存原料类型，位置与左侧背景对齐 */
        private MaterialSlot(SimpleContainer inventory, int index, int top, Item material) {
            super(inventory, index, BenchLayout.INPUT_X, top);
            this.material = material;
        }

        /** 普通点击和快速移动使用相同的放入限制 */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(material);
        }
    }

    /** 成品槽只允许拿取已装好的物品 */
    private static final class ProductSlot extends Slot {
        /** 把成品放在界面右侧 */
        private ProductSlot(SimpleContainer inventory, int index) {
            super(inventory, index, BenchLayout.RESULT_X, BenchLayout.RESULT_Y);
        }

        /** 禁止手动塞入物品 */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
