package dev.sapphirelogic.tools.memory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 把本版的邻居更新、支撑检查和右键事件交给共用存储逻辑 */
public final class MemoryCellBlock extends MemoryBoard {
    /** 机身沿用方块清单提供的属性 */
    public MemoryCellBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 接头收到邻居通知后安排下一次采样 */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   BlockPos sourcePos, boolean moved) {
        request(level, pos);
    }

    /** 支撑或侧面板子改变时刷新接缝 */
    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos next) {
        return adjust(state, side, neighbor, level, pos);
    }

    /** 空手才能操作机身，避免用蓝晶粉布线时改动接缝 */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.getItemInHand(hand).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            var message = RegisterLinks.interact(server, pos, player, hit);
            player.displayClientMessage(message, true);
        }
        return InteractionResult.SUCCESS;
    }
}
