package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.signal.OscillatorBlock;

/** 紫晶振荡器是可调节拍的单向蓝晶信号源 */
public final class OscillatorBlocks implements BlockModule {
    /** 节拍元件从振荡器开始，放置方向决定输出端 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition clock = blocks.add("amethyst_oscillator.png", "紫晶振荡器", "Amethyst Oscillator");
        clock.item.inSection(CreativeSection.TIMING, 10);
        clock.item.lore("空手右键调周期，潜行右键启停", "Use to set period · Sneak-use to start or stop");
        clock.item.lore("蓝色端输出脉冲", "Pulses leave the blue end");
        clock.strength(1.2F, 3.5F);
        clock.noOcclusion();
        clock.noRedstoneConduction();
        clock.breaksWhenPushed();
        clock.createWith(OscillatorBlock::new);
    }
}
