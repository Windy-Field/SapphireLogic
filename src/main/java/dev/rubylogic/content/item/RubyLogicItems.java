package dev.rubylogic.content.item;

import dev.rubylogic.tools.item.ItemCatalog;
import dev.rubylogic.tools.item.ItemDefinition;
import dev.rubylogic.tools.item.ItemModule;
import dev.rubylogic.tools.item.ItemTab;
import dev.rubylogic.tools.wire.RubyWireFactory;

/** 红晶电路材料，创造栏类型和排列位置跟着每件物品一起设置 */
public final class RubyLogicItems implements ItemModule {
    /** 【接口固定】每件物品先填写贴图和中英文名称，再设置自己的属性 */
    @Override
    public void define(ItemCatalog items) {
        // 【红晶粉】研磨红晶得到的基础材料
        ItemDefinition dust = items.add("ruby_dust.png", "红晶粉", "Ruby Dust");
        dust.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone"); // 紧跟原版红石粉
        dust.stacksTo(64);
        // 右键铺线，保留原来的贴图、物品 ID 和配方
        dust.placeAs(new RubyWireFactory());
        dust.lore("细小的晶粒在光下闪烁", "Tiny crystals catch the light");

        // 【精铜丝】两块铜锭可以加工成六卷
        ItemDefinition wire = items.add("copper_wire.png", "精铜丝", "Fine Copper Wire");
        wire.afterItem(ItemTab.REDSTONE_BLOCKS, "rubylogic:ruby_dust"); // 紧跟红晶粉
        wire.stacksTo(64);
        wire.lore("细铜丝绕成紧密的线圈", "A tight coil of fine copper wire");

        // 【红晶触点】红晶粉和精铜丝合成的基础零件
        ItemDefinition contact = items.add("ruby_contact.png", "红晶触点", "Ruby Contact");
        contact.afterItem(ItemTab.REDSTONE_BLOCKS, "rubylogic:copper_wire"); // 紧跟精铜丝
        contact.stacksTo(64);
        contact.lore("一粒红晶嵌在铜座上", "A ruby grain set in a copper mount");
    }
}
