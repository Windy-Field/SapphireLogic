package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.machine.Transport;
import dev.sapphirelogic.tools.progress.CircuitProgress;
import dev.sapphirelogic.tools.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 纸带保存在方块里，关闭界面后机器仍按设定节拍工作 */
public final class ReaderEntity extends ReaderInventory {
    /** 使用原版容器的距离校验、命名和拆除掉落 */
    public ReaderEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** 处理同一台机器上来自菜单或快速开关的操作 */
    public boolean press(int action) {
        ItemStack sheet = getItem(0);
        if (level == null || level.isClientSide() || isRemoved()) {
            return false;
        }
        if (action >= 0 && action < TapeCode.LENGTH) {
            if (!accepts(sheet) || transport.get(Transport.MODE) == Transport.PLAYING) {
                return false;
            }
            setItem(0, TapeCode.punch(sheet, ReaderModule.STRIP, action));
            return true;
        }
        if (action == ReaderMenu.SPEED) {
            transport.changeSpeed();
        } else if (action == ReaderMenu.RESET) {
            transport.stop();
        } else if (!sheet.is(ReaderModule.STRIP)) {
            return false;
        } else if (action == ReaderMenu.STEP) {
            transport.step();
        } else if (action == ReaderMenu.PLAY) {
            if (transport.get(Transport.MODE) == Transport.PLAYING) {
                transport.stop();
            } else {
                transport.play();
            }
        } else {
            return false;
        }
        setChanged();
        return true;
    }

    /** 菜单和潜行快捷键共用播放判定，暂停或播放恒定信号都不计入进度 */
    public boolean press(int action, Player player) {
        if (!press(action)) {
            return false;
        }
        if (action == ReaderMenu.PLAY && transport.get(Transport.MODE) == Transport.PLAYING) {
            int pattern = TapeCode.read(getItem(0));
            if (TapeCode.changes(pattern)) {
                CircuitProgress.award(player, "eight_beats");
            }
        }
        return true;
    }

    /** 空白纸和本机纸带都可装入，其他物品无法通过漏斗绕过检查 */
    static boolean accepts(ItemStack stack) {
        return stack.is(ReaderModule.STRIP) || TapeCode.isBlank(stack);
    }

    /** 空闲时跳过取物和方块更新 */
    static void tick(Level level, BlockPos pos, BlockState state, ReaderEntity reader) {
        if (reader.transport.tick()) {
            reader.setChanged();
        }
    }

    /** 换带时先归零，防止沿用旧带的读头和电平 */
    @Override
    public void setItem(int slot, ItemStack stack) {
        transport.stop();
        super.setItem(slot, stack);
    }

    /** 取出纸带后及时断电，包括漏斗和快捷移动 */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        ItemStack stack = getItem(0);
        if (!stack.is(ReaderModule.STRIP)) {
            transport.stop();
        }
        updateOutput(stack);
    }

    /** 只在输出变化时通知邻居，读头移动不引发整条网络重新计算 */
    private void updateOutput(ItemStack stack) {
        BlockState current = getBlockState();
        int head = transport.get(Transport.HEAD);
        boolean reading = transport.get(Transport.MODE) != Transport.STOPPED;
        boolean powered = reading && TapeCode.high(TapeCode.read(stack), head);
        BlockState next = current.setValue(ReaderBlock.POWER, powered);
        next = next.setValue(ReaderBlock.HEAD, head);
        next = next.setValue(ReaderBlock.LOADED, !stack.isEmpty());
        if (current == next) {
            return;
        }
        if (current.getValue(ReaderBlock.POWER) != powered) {
            level.setBlock(worldPosition, next, Block.UPDATE_ALL);
            WireNetwork.updateAround(level, worldPosition);
        } else {
            level.setBlock(worldPosition, next, Block.UPDATE_CLIENTS);
        }
    }

    /** 每个窗口共用方块的槽位与播放进度 */
    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ReaderMenu(id, inventory, this, transport);
    }

    /** 让资源包和客户端语言控制标题 */
    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    /** 纸带槽只有一个位置 */
    @Override
    public int getContainerSize() {
        return 1;
    }

    /** 一次只处理一张，剩下的纸留在背包 */
    @Override
    public int getMaxStackSize() {
        return 1;
    }

    /** 自动化投料与玩家投料使用相同判定 */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && accepts(stack);
    }

}
