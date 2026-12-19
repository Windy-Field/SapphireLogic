package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemModule;
import dev.sapphirelogic.tools.item.ItemTab;

/**
 * 蓝宝石物品配置，新增其他材料时可以复制这个类并改名
 */
public final class SapphireItems implements ItemModule {
    /**
     * 【接口固定】把本模块的物品加入清单，贴图放在 textures/item 下
     */
    @Override
    public void define(ItemCatalog items) {
        // 【蓝宝石】原材料栏跟在钻石后面，红石栏跟在红石矿石后面
        ItemDefinition sapphire = items.add("sapphire.png", "蓝宝石", "Sapphire");
        sapphire.afterItem(ItemTab.INGREDIENTS, "minecraft:diamond");
        sapphire.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_ore");

        sapphire.stacksTo(64);
        // 【可选】删掉想试的那一行开头的 //，保存后重新启动游戏
        // 防火、附魔闪光和物品说明可以分开用，闪光不会真的附魔
        // sapphire.fireResistant();
        // sapphire.glint(true);
        sapphire.lore("来自深层岩洞", "Found in deep caves");

        // 【可选】想试试能吃的蓝宝石，先启用 food，再按需开启下面两项
        // sapphire.food(4, 0.2F);
        // sapphire.alwaysEdible();
        // sapphire.useCooldown(2.0F);
    }
}
