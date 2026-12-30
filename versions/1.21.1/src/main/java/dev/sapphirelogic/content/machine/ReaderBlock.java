package dev.sapphirelogic.content.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 将原版的方块交互交给共用的读带机逻辑 */
public final class ReaderBlock extends ReaderBody {
    private static final MapCodec<ReaderBlock> CODEC = simpleCodec(ReaderBlock::new);

    /** 注册表用机身属性恢复方块 */
    @Override
    protected MapCodec<ReaderBlock> codec() {
        return CODEC;
    }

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

    /** 旧版带容器方块默认不可见，这里使用机身和活动读头模型 */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** 只有真正拆除方块才掉落纸带，读头前进和通断电不会清空机器 */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof ReaderEntity reader) {
            Containers.dropContents(level, pos, reader);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
