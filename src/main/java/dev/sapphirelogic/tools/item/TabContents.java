package dev.sapphirelogic.tools.item;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.List;

/** 1.19.4 及以上版本使用相同的物品展示回调 */
final class TabContents implements CreativeModeTab.DisplayItemsGenerator {
    private final List<Item> items;

    /** 保存已经按分组排好的物品 */
    TabContents(List<Item> items) {
        this.items = items;
    }

    /** 交给游戏同时维护分类与搜索，避免自己再追加一次 */
    @Override
    public void accept(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        for (Item item : items) {
            output.accept(item);
        }
    }
}
