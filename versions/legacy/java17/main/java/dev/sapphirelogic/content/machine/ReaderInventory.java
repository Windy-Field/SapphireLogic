package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.Transport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 只处理槽位和存档格式，按键及电平更新由各版本共用的 ReaderEntity 负责 */
abstract class ReaderInventory extends BaseContainerBlockEntity {
    protected final Transport transport = new Transport();
    private final NonNullList<ItemStack> contents = NonNullList.withSize(1, ItemStack.EMPTY);

    /** 把纸带槽绑定到所在的读带机 */
    protected ReaderInventory(BlockPos pos, BlockState state) {
        super(ReaderModule.ENTITY, pos, state);
    }

    /** 旧版需要容器自己报告空槽 */
    @Override
    public boolean isEmpty() {
        return contents.get(0).isEmpty();
    }

    /** 读带机始终只有一个槽位 */
    @Override
    public ItemStack getItem(int slot) {
        return contents.get(slot);
    }

    /** 取出纸带后同步停机 */
    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack taken = ContainerHelper.removeItem(contents, slot, count);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    /** 拆机掉落时由调用者统一通知周围的线路 */
    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(contents, slot);
    }

    /** 原版漏斗和玩家都只能一次放一张纸 */
    @Override
    public void setItem(int slot, ItemStack stack) {
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        contents.set(slot, stack);
        setChanged();
    }

    /** 方块被替换或玩家离开八格后关闭界面 */
    @Override
    public boolean stillValid(Player player) {
        if (level == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        double centerX = worldPosition.getX() + 0.5;
        double centerY = worldPosition.getY() + 0.5;
        double centerZ = worldPosition.getZ() + 0.5;
        return player.distanceToSqr(centerX, centerY, centerZ) <= 64.0;
    }

    /** 清空槽位后停止播放 */
    @Override
    public void clearContent() {
        contents.clear();
        setChanged();
    }

    /** 和原版箱子一样保存物品，同时记住读头和速度 */
    @Override
    protected void saveAdditional(CompoundTag output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, contents);
        output.putInt("head", transport.get(Transport.HEAD));
        output.putInt("mode", transport.get(Transport.MODE));
        output.putInt("speed", transport.get(Transport.SPEED));
        output.putInt("elapsed", transport.elapsed());
    }

    /** 世界加载完成后继续播，缺少纸带时停止 */
    @Override
    public void load(CompoundTag input) {
        super.load(input);
        contents.clear();
        ContainerHelper.loadAllItems(input, contents);
        int head = input.getInt("head");
        int mode = input.getInt("mode");
        int speed = Transport.DEFAULT_SPEED;
        if (input.contains("speed")) {
            speed = input.getInt("speed");
        }
        transport.restore(head, mode, speed, input.getInt("elapsed"));
        if (!getItem(0).is(ReaderModule.STRIP)) {
            transport.stop();
        }
    }
}
