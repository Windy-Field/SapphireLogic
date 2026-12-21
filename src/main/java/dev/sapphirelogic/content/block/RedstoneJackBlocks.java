package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.converter.RedstoneJack;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;

/** 红石接线端子与转换器放在一起 */
public final class RedstoneJackBlocks implements BlockModule {
    public static final String ID = "redstone_jack";

    /** 端子薄板可以附着在六个支撑面上 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition jack = blocks.add(ID + ".png", "红石接线端子", "Redstone Terminal");
        jack.item.afterItem(ItemTab.REDSTONE_BLOCKS, "sapphirelogic:" + SapphireCodecBlocks.ID);
        jack.item.lore("金口接四位总线，红端接红石，右键换向", "Gold bus, redstone at the back. Use to reverse.");
        jack.strength(0.3F, 0.5F);
        jack.noOcclusion();
        jack.noRedstoneConduction();
        jack.breaksWhenPushed();
        jack.createWith(new RedstoneJack.Factory());
    }
}
