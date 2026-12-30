package dev.sapphirelogic.tools.signal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 接入当前游戏版本的右键事件和快捷栏上方的提示 */
public final class OscillatorBlock extends CrystalClock {
    /** 复用主模组登记的方块属性 */
    public OscillatorBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 调档和启停只在服务端各执行一次 */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel) {
            player.displayClientMessage(adjust(level, pos, state, player), true);
        }
        return InteractionResult.SUCCESS;
    }
}
