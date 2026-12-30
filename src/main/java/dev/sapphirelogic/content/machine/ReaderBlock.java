package dev.sapphirelogic.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 将原版的方块交互交给共用的读带机逻辑 */
public final class ReaderBlock extends ReaderBody {
    /** 各版本共用机身状态和正面输出 */
    public ReaderBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 右键打开界面，潜行空手时切换播放 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return open(level, pos, player);
    }
}
