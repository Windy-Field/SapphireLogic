package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;
import dev.sapphirelogic.tools.signal.SapphireButton;

/** 蓝晶按钮的物品和方块配置 */
public final class SapphireButtonBlocks implements BlockModule {
    /** 在红石方块栏中展示，放置后只参与蓝晶电路 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition button = blocks.add("sapphire_button.png", "蓝晶按钮", "Sapphire Button");
        button.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:stone_button");
        button.item.lore("按下后接通一秒", "Sends a one-second pulse");

        button.strength(0.5F, 0.5F);
        button.noCollision();
        button.noOcclusion();
        button.breaksWhenPushed();
        button.noRedstoneConduction();
        button.createWith(new SapphireButton.Factory());
    }
}
