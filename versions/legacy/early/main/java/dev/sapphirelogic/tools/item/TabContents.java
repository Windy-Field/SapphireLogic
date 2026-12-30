package dev.sapphirelogic.tools.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** 旧版先创建页面，直到游戏显示它时才需要读取图标和清单 */
final class TabContents implements Consumer<List<ItemStack>>, Supplier<ItemStack> {
    private List<Item> items = List.of();
    private Supplier<ItemStack> icon;

    /** 物品登记结束后提供内容 */
    void load(Supplier<ItemStack> icon, List<Item> items) {
        this.icon = icon;
        this.items = items;
    }

    /** 提前查询图标时返回空物品堆 */
    @Override
    public ItemStack get() {
        if (icon == null) {
            return ItemStack.EMPTY;
        }
        return icon.get();
    }

    /** Fabric 的自定义展示会取代默认顺序，搜索仍由原版处理 */
    @Override
    public void accept(List<ItemStack> entries) {
        for (Item item : items) {
            entries.add(new ItemStack(item));
        }
    }
}
