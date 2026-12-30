package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StoneButtonBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 复用原版按钮的摆放、选框和操作，输出交给蓝宝石端口 */
public final class SapphireButton extends StoneButtonBlock implements SwitchPort {
    // 本版直接沿用原版石按钮固定的二十刻，手册需要用这个时长绘制按下和弹回
    public static final int PULSE_TICKS = 20;

    /** 使用原版按钮的交互规则 */
    private SapphireButton(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 禁止原版红石粉自动接到这个开关上 */
    @Override
    public boolean isSignalSource(BlockState state) {
        return false;
    }

    /** 不向相邻的原版元件提供弱充能 */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    /** 不强充能支撑方块，避免从背面串入红石线路 */
    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    /** 由方块清单创建蓝晶按钮 */
    public static final class Factory implements PlacedBlockFactory {
        /** 沿用方块登记时设置的属性 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            return new SapphireButton(properties);
        }
    }
}
