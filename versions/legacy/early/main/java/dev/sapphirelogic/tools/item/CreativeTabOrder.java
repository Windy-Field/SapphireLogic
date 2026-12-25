package dev.sapphirelogic.tools.item;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 旧版使用固定的创造栏，多个新分类可以合并到同一个旧分类 */
public final class CreativeTabOrder {
    private static Map<Item, List<CreativeModeTab>> registered = Map.of();
    private final Map<Item, List<CreativeModeTab>> tabs = new HashMap<>();

    /** 从内容清单读取分类，保留同时属于两个栏目的物品 */
    public void add(ItemDefinition definition, Item item) {
        List<CreativeModeTab> choices = new ArrayList<>();
        for (TabPosition position : definition.getTabPositions()) {
            CreativeModeTab tab = category(position.getTab());
            if (!choices.contains(tab)) {
                choices.add(tab);
            }
        }
        tabs.put(item, List.copyOf(choices));
    }

    /** 全部物品注册后再把结果交给创造栏 */
    public void register() {
        registered = Map.copyOf(tabs);
    }

    /** 只处理本模组物品，旧版的搜索页也要能找到它们 */
    public static boolean includes(Item item, CreativeModeTab tab) {
        List<CreativeModeTab> choices = registered.get(item);
        if (choices == null) {
            return false;
        }
        return tab == CreativeModeTab.TAB_SEARCH || choices.contains(tab);
    }

    /** 旧版没有自然方块栏，矿石跟随石头放到建筑方块 */
    private CreativeModeTab category(ItemTab tab) {
        if (tab == ItemTab.REDSTONE_BLOCKS) {
            return CreativeModeTab.TAB_REDSTONE;
        }
        if (tab == ItemTab.INGREDIENTS) {
            return CreativeModeTab.TAB_MATERIALS;
        }
        if (tab == ItemTab.FUNCTIONAL_BLOCKS) {
            return CreativeModeTab.TAB_DECORATIONS;
        }
        return CreativeModeTab.TAB_BUILDING_BLOCKS;
    }
}
