package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.signal.SignalClock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/** 把当前版本的右键、邻居变化和底板支撑事件接到延时器 */
final class DelayBlock extends DelayBody {
    /** 接收方块清单配置好的硬度和碰撞属性 */
    DelayBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 空手操作只调一档，持有物品时保留正常的放置操作 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            player.sendOverlayMessage(adjust(level, pos, state, player));
        }
        return InteractionResult.SUCCESS;
    }

    /** 邻居变化后只预约一次采样，避免递归更新 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   Orientation orientation, boolean moved) {
        SignalClock.request(level, pos, this);
    }

    /** 支撑消失时由原版掉落处理返还延时器 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction side, BlockPos next,
                                     BlockState neighbor, RandomSource random) {
        if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }
}
