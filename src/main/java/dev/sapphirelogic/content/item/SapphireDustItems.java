package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemModule;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.wire.SapphireWireFactory;

/** 蓝晶粉的物品设置 */
public final class SapphireDustItems implements ItemModule {
    /** 设置贴图、创造栏位置和背包属性 */
    @Override
    public void define(ItemCatalog items) {
        // 【蓝晶粉】研磨蓝宝石得到的基础材料
        ItemDefinition dust = items.add("sapphire_dust.png", "蓝晶粉", "Sapphire Dust");
        dust.inSection(CreativeSection.SIGNALS, 10);
        dust.stacksTo(64);
        // 右键铺线，保留原来的贴图、物品 ID 和配方
        dust.placeAs(new SapphireWireFactory());
        dust.lore("通电时接触裸线会触电", "Powered bare wire shocks on contact");
        dust.lore("穿皮革靴或加装绝缘盖板可以防护", "Wear leather boots or fit an insulating cover");
    }
}
