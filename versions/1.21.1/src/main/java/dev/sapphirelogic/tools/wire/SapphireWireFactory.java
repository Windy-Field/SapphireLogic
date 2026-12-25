package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import java.util.function.ToIntFunction;

/** 蓝晶粉的放置属性，表面发光与周围亮度使用同一个通电状态 */
public final class SapphireWireFactory implements PlacedBlockFactory, BlockBehaviour.StatePredicate, ToIntFunction<BlockState> {
    private static final int LIGHT = 7;

    /** 线路沿用薄层模型，通电时让表面在黑暗中也能显示亮蓝色 */
    @Override
    public Block create(BlockBehaviour.Properties properties) {
        properties.noCollission();
        properties.instabreak();
        properties.pushReaction(PushReaction.DESTROY);
        properties.emissiveRendering(this);
        properties.lightLevel(this);
        return new SapphireWireBlock(properties);
    }

    /** 只有通电的粉末使用自发光渲染 */
    @Override
    public boolean test(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(SapphireWireBlock.POWERED);
    }

    /** 返回原版方块光照等级，断电后恢复为零 */
    @Override
    public int applyAsInt(BlockState state) {
        if (state.getValue(SapphireWireBlock.POWERED)) {
            return LIGHT;
        }
        return 0;
    }
}
