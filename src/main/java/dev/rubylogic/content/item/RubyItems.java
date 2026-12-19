package dev.rubylogic.content.item;

import dev.rubylogic.tools.item.ItemCatalog;
import dev.rubylogic.tools.item.ItemDefinition;
import dev.rubylogic.tools.item.ItemModule;
import dev.rubylogic.tools.item.ItemTab;

/**
 * 红晶物品配置，新增其他材料时可以复制这个类并改名
 */
public final class RubyItems implements ItemModule {
    /**
     * 【接口固定】把本模块的物品加入清单，贴图放在 textures/item 下
     */
    @Override
    public void define(ItemCatalog items) {
        // 【红晶】原材料栏跟在钻石后面，红石栏跟在红晶触点后面
        ItemDefinition ruby = items.add("ruby.png", "红晶", "Ruby Crystal");
        ruby.afterItem(ItemTab.INGREDIENTS, "minecraft:diamond");
        ruby.afterItem(ItemTab.REDSTONE_BLOCKS, "rubylogic:ruby_contact");

        ruby.stacksTo(64);
        // 【可选】删掉想试的那一行开头的 //，保存后重新启动游戏
        // 防火、附魔闪光和物品说明可以分开用，闪光不会真的附魔
        // ruby.fireResistant();
        // ruby.glint(true);
        ruby.lore("来自深层岩洞", "Found in deep caves");

        // 【可选】想试试能吃的红晶，先启用 food，再按需开启下面两项
        // ruby.food(4, 0.2F);
        // ruby.alwaysEdible();
        // ruby.useCooldown(2.0F);
    }
}
