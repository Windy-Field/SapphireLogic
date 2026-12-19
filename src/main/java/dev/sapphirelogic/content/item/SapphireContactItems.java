package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemModule;
import dev.sapphirelogic.tools.item.ItemTab;

/** 蓝晶触点的物品设置 */
public final class SapphireContactItems implements ItemModule {
    /** 设置贴图、创造栏位置和背包属性 */
    @Override
    public void define(ItemCatalog items) {
        // 【蓝晶触点】蓝晶粉和精铜丝合成的基础零件
        ItemDefinition contact = items.add("sapphire_contact.png", "蓝晶触点", "Sapphire Contact");
        contact.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:tripwire_hook");
        contact.stacksTo(64);
        contact.lore("一粒蓝宝石嵌在铜座上", "A sapphire grain set in a copper mount");
    }
}
