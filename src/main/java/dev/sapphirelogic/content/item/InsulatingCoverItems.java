package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemModule;

/** 盖板是蓝晶粉的附件，背包里单独堆叠，放下后与线路共用一格 */
public final class InsulatingCoverItems implements ItemModule {
    /** 在电路材料中紧跟蓝晶粉，说明装卸方式 */
    @Override
    public void define(ItemCatalog items) {
        ItemDefinition cover = items.add("insulating_cover.png", "绝缘盖板", "Insulating Cover");
        cover.inSection(CreativeSection.SIGNALS, 11);
        cover.stacksTo(64);
        cover.lore("右键蓝晶粉盖住线路，防止触电", "Use on sapphire dust to prevent shocks");
        cover.lore("盖好后可在上面铺蓝晶粉或红石粉", "Add sapphire dust or redstone dust on top");
        cover.lore("下层拐弯时，上层接另一个角", "A bend below leaves the opposite bend above");
        cover.lore("潜行空手右键逐层取下", "Sneak and use an empty hand to lift one layer");
    }
}
