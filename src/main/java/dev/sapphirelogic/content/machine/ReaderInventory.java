package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.Transport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 只处理槽位和存档格式，按键及电平更新由各版本共用的 ReaderEntity 负责 */
abstract class ReaderInventory extends BaseContainerBlockEntity {
    protected final Transport transport = new Transport();
    private NonNullList<ItemStack> contents = NonNullList.withSize(1, ItemStack.EMPTY);

    /** 把纸带槽绑定到所在的读带机 */
    protected ReaderInventory(BlockPos pos, BlockState state) {
        super(ReaderModule.ENTITY, pos, state);
    }

    /** 返回原版容器操作用的物品列表 */
    @Override
    protected NonNullList<ItemStack> getItems() {
        return contents;
    }

    /** 恢复方块物品携带的容器数据 */
    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        contents = items;
    }

    /** 和原版箱子一样保存物品，同时记住读头和速度 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, contents);
        output.putInt("head", transport.get(Transport.HEAD));
        output.putInt("mode", transport.get(Transport.MODE));
        output.putInt("speed", transport.get(Transport.SPEED));
        output.putInt("elapsed", transport.elapsed());
    }

    /** 世界加载完成后继续播，缺少纸带时停止 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        contents.clear();
        ContainerHelper.loadAllItems(input, contents);
        int head = input.getIntOr("head", 0);
        int mode = input.getIntOr("mode", Transport.STOPPED);
        int speed = input.getIntOr("speed", Transport.DEFAULT_SPEED);
        transport.restore(head, mode, speed, input.getIntOr("elapsed", 0));
        if (!getItem(0).is(ReaderModule.STRIP)) {
            transport.stop();
        }
    }
}
