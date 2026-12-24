package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.converter.RedstoneJack;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;

/** 信号接线端子与转换器放在一起 */
public final class RedstoneJackBlocks implements BlockModule {
    public static final String ID = "redstone_jack";

    /** 端子薄板可以附着在六个支撑面上 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition jack = blocks.add(ID + ".png", "信号接线端子", "Signal Terminal");
        jack.item.afterItem(ItemTab.REDSTONE_BLOCKS, "sapphirelogic:" + SapphireCodecBlocks.ID);
        jack.item.lore("右键换向，潜行右键切换红石或蓝晶", "Use to reverse. Sneak-use to switch signal type.");
        jack.item.lore("中央接线，四边和底面收发信号", "Connect at the center. All four edges and the base carry signals.");
        jack.item.lore("红石强度不衰减，剪线或换模式掉粉", "Redstone keeps its strength. Cutting or switching drops dust.");
        jack.strength(0.3F, 0.5F);
        jack.noOcclusion();
        jack.noRedstoneConduction();
        jack.breaksWhenPushed();
        jack.createWith(new RedstoneJack.Factory());
    }
}
