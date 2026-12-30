package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.memory.MemoryCellBlock;

/** 一块底板保存一位，玩家可以把同向的底板横向拼成寄存器 */
public final class MemoryCellBlocks implements BlockModule {
    public static final String ID = "memory_cell";

    /** 把接线方向和拼接方法写在背包提示里 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition cell = blocks.add(ID + ".png", "蓝晶存储单元", "Sapphire Memory Cell");
        cell.item.inSection(CreativeSection.CONNECTIONS, 0);
        cell.item.lore("后接数据，前接输出，左接时钟，右接复位", "Data at back · Output in front · Clock left · Reset right");
        cell.item.lore("时钟从灭到亮时存入一位", "Stores one bit on the rising clock edge");
        cell.item.lore("空手潜行右键点两侧，拼接或断开", "Sneak-use either side empty-handed to join or split");
        cell.strength(0.2F, 0.5F);
        cell.noOcclusion();
        cell.noRedstoneConduction();
        cell.breaksWhenPushed();
        cell.createWith(MemoryCellBlock::new);
    }
}
