package dev.sapphirelogic.tools.ore;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

import java.util.function.ToIntFunction;

/** 注册矿石时补充随状态改变的亮度、随机刻和石质音效 */
final class OreFactory implements PlacedBlockFactory, ToIntFunction<BlockState> {
    private static final int LIGHT = 9;
    private final boolean deep;
    private final int particleColor;

    /** 生成资源时只记录设置，进入游戏后才创建方块 */
    OreFactory(boolean deep, int particleColor) {
        this.deep = deep;
        this.particleColor = particleColor;
    }

    /** 普通矿石沿用默认石头音效，深层矿石使用深板岩音效 */
    @Override
    public Block create(BlockBehaviour.Properties properties) {
        properties.instrument(NoteBlockInstrument.BASEDRUM);
        properties.randomTicks();
        properties.lightLevel(this);
        if (deep) {
            properties.sound(BlockSoundSets.DEEPSLATE);
        }
        return new ReactiveOreBlock(properties, particleColor);
    }

    /** 只有被碰亮的矿石才发光 */
    @Override
    public int applyAsInt(BlockState state) {
        if (state.getValue(BlockStateProperties.LIT)) {
            return LIGHT;
        }
        return 0;
    }
}
