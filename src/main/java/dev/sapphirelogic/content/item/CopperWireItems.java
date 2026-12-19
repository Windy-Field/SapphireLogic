package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemModule;
import dev.sapphirelogic.tools.item.ItemTab;

/** 精铜丝的物品设置 */
public final class CopperWireItems implements ItemModule {
    /** 设置贴图、创造栏位置和背包属性 */
    @Override
    public void define(ItemCatalog items) {
        // 【精铜丝】四块铜锭和一份蓝晶粉可以加工成六卷
        ItemDefinition wire = items.add("copper_wire.png", "精铜丝", "Fine Copper Wire");
        wire.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:string");
        wire.stacksTo(64);
        wire.lore("细铜丝绕成紧密的线圈", "A tight coil of fine copper wire");
    }
}
