package dev.sapphirelogic.resonance.content.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.base.SimpleEnergyItem;

/** 使用通用电量组件，兼容同一能源接口的充电器和供电槽 */
public final class SapphireCell extends Item implements SimpleEnergyItem {
    public static final long CAPACITY = 8000;

    /** 电量与物品本身一同保存，不按损耗工具处理 */
    SapphireCell(Properties settings) {
        super(settings);
    }

    /** 一节电池满电可让蓝晶电动机连续运行一千刻 */
    @Override
    public long getEnergyCapacity(ItemStack stack) {
        return CAPACITY;
    }

    /** 手持充电允许一次充满，其他充电器仍可按自身速度工作 */
    @Override
    public long getEnergyMaxInput(ItemStack stack) {
        return CAPACITY;
    }

    /** 电动机能一次接收整节电池的电量 */
    @Override
    public long getEnergyMaxOutput(ItemStack stack) {
        return CAPACITY;
    }

    /** 充电后才显示蓝条，空电池保留完整的下端铜帽 */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getStoredEnergy(stack) > 0;
    }

    /** 使用原版物品栏的十三像素刻度，尚有余电时至少亮一格 */
    @Override
    public int getBarWidth(ItemStack stack) {
        long stored = Math.clamp(getStoredEnergy(stack), 0L, CAPACITY);
        return (int) Math.ceilDiv(stored * 13, CAPACITY);
    }

    /** 沿用蓝晶线路的通电颜色 */
    @Override
    public int getBarColor(ItemStack stack) {
        return 0x2586FF;
    }
}
