package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;
import dev.sapphirelogic.tools.signal.SapphireLever;

/** 蓝晶拉杆的物品和方块配置 */
public final class SapphireLeverBlocks implements BlockModule {
    /** 在红石方块栏中展示，放置后只参与蓝晶电路 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition lever = blocks.add("sapphire_lever.png", "蓝晶拉杆", "Sapphire Lever");
        lever.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:lever");
        lever.item.lore("拨动一次切换开关状态", "Toggle a sapphire circuit");

        lever.strength(0.5F, 0.5F);
        lever.noCollision();
        lever.noOcclusion();
        lever.breaksWhenPushed();
        lever.noRedstoneConduction();
        lever.createWith(new SapphireLever.Factory());
    }
}
