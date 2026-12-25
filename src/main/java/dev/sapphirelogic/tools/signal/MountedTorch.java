package dev.sapphirelogic.tools.signal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 各游戏版本的邻居更新参数不同，统一按实际安装面检查支撑 */
abstract class MountedTorch extends RedstoneTorchBlock {
    /** 注册属性由蓝晶火把工厂提供 */
    protected MountedTorch(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 新版另有独立的红石读数入口，始终保持为零 */
    @Override
    protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }

    /** 支撑消失时交给游戏拆除并掉落火把 */
    @Override
    public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                  BlockPos pos, Direction side, BlockPos neighborPos,
                                  BlockState neighbor, RandomSource random) {
        if (side == SapphireTorch.supportSide(state) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }
}
