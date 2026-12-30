package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemModule;
import dev.sapphirelogic.tools.item.CreativeSection;

/** 蓝晶触点的物品设置 */
public final class SapphireContactItems implements ItemModule {
    /** 设置贴图、创造栏位置和背包属性 */
    @Override
    public void define(ItemCatalog items) {
        // 【蓝晶触点】蓝晶粉和精铜丝合成的基础零件
        ItemDefinition contact = items.add("sapphire_contact.png", "蓝晶触点", "Sapphire Contact");
        contact.inSection(CreativeSection.MATERIALS, 20);
        contact.stacksTo(64);
        contact.lore("用于装配逻辑门和转换器", "Used in gates and converters");
    }
}
