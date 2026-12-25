package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 复用原版拉杆的摆放、选框和操作，输出交给蓝宝石端口 */
public final class SapphireLever extends LeverBlock implements SwitchPort {
    /** 使用原版拉杆的交互规则 */
    private SapphireLever(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 禁止原版红石粉自动接到这个开关上 */
    @Override
    protected boolean isSignalSource(BlockState state) {
        return false;
    }

    /** 不向相邻的原版元件提供弱充能 */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    /** 不强充能支撑方块，避免从背面串入红石线路 */
    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    /** 由方块清单创建蓝晶拉杆 */
    public static final class Factory implements PlacedBlockFactory {
        /** 沿用方块登记时设置的属性 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            return new SapphireLever(properties);
        }
    }
}
