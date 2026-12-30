package dev.sapphirelogic.tools.converter;

import dev.sapphirelogic.tools.signal.SignalClock;
import dev.sapphirelogic.tools.signal.TimedDevice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 把各版本的交互、邻居通知和强充能回调接到同一套转换规则上 */
abstract class ConverterPlatform extends Block implements TimedDevice {
    /** 继承清单里设置的材料、硬度和碰撞箱 */
    ConverterPlatform(BlockBehaviour.Properties settings) {
        super(settings);
    }

    /** 单比特转换器的红石口在背面，四位编译码器的红石口在底面 */
    public abstract Direction redSide(BlockState state);

    /** 切换输入方向，返回要显示在快捷栏上方的提示 */
    abstract Component changeMode(ServerLevel level, BlockPos pos, BlockState state);

    /** 由服务端切换方向，只有操作这台设备的玩家会收到提示 */
    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                             Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer user) {
            Component hint = changeMode(server, pos, state);
            user.displayClientMessage(hint, true);
        }
        return InteractionResult.SUCCESS;
    }

    /** 同一刻内多个接头都发生变化时，等电平稳定后一起采样 */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                BlockPos sourcePos, boolean moved) {
        SignalClock.request(level, pos, this);
    }

    /** 设备被拆掉时，通知原来受强充能的方块 */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (!next.is(this) && level instanceof ServerLevel) {
            notifyRedOutput(level, pos, state);
        }
    }

    /** 红石口相邻的一格已收到常规更新，这里补上它另一侧的通知 */
    void notifyRedOutput(Level level, BlockPos pos, BlockState state) {
        if (isSignalSource(state)) {
            Direction side = redSide(state);
            level.updateNeighborsAtExceptFromFacing(pos.relative(side), this, side.getOpposite());
        }
    }
}
