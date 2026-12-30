package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.signal.SapphireLever;

/** 蓝晶拉杆的物品和方块配置 */
public final class SapphireLeverBlocks implements BlockModule {
    /** 在蓝晶逻辑栏的信号分组中展示 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition lever = blocks.add("sapphire_lever.png", "蓝晶拉杆", "Sapphire Lever");
        lever.item.inSection(CreativeSection.SIGNALS, 30);
        lever.item.lore("控制蓝晶线路", "Controls sapphire circuits");

        lever.strength(0.5F, 0.5F);
        lever.noCollision();
        lever.noOcclusion();
        lever.breaksWhenPushed();
        lever.noRedstoneConduction();
        lever.createWith(new SapphireLever.Factory());
    }
}
