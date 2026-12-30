package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.machine.DelayBody;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.signal.DelayLine;

/** 蓝晶延时器把一次脉冲的接通和断开一起推迟 */
public final class SapphireDelayBlocks implements BlockModule {
    public static final String ID = "sapphire_delay";

    /** 和振荡器相邻，提示玩家按游戏刻调节延时 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition delay = blocks.add(ID + ".png", "蓝晶延时器", "Sapphire Delay");
        delay.item.inSection(CreativeSection.TIMING, 20);
        String range = DelayLine.MIN + "–" + DelayLine.MAX;
        delay.item.lore("后接输入，前接输出 · " + range + " 游戏刻", "Back to front · " + range + " game ticks");
        delay.item.lore("空手右键增加，潜行右键减少", "Use with an empty hand to increase · Sneak to decrease");
        delay.strength(0.2F, 0.5F);
        delay.noOcclusion();
        delay.noRedstoneConduction();
        delay.breaksWhenPushed();
        delay.createWith(DelayBody::create);
    }
}
