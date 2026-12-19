package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;
import dev.sapphirelogic.tools.signal.SapphireLamp;

/** 蓝晶指示灯的物品和方块配置 */
public final class SapphireLampBlocks implements BlockModule {
    /** 在红石方块栏中展示，放置后只参与蓝晶电路 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition lamp = blocks.add("sapphire_lamp.png", "蓝晶指示灯", "Sapphire Indicator Lamp");
        lamp.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_lamp");
        lamp.item.lore("接收到蓝晶信号时亮起", "Lights up with a sapphire signal");

        lamp.strength(0.3F, 0.3F);
        lamp.sound(BlockDefinition.Sound.GLASS);
        lamp.noRedstoneConduction();
        lamp.createWith(new SapphireLamp.Factory());
    }
}
