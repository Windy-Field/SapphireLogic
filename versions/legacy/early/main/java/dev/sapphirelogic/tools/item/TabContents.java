package dev.sapphirelogic.tools.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** 旧版先创建页面，直到游戏显示它时才需要读取图标和清单 */
final class TabContents implements Consumer<List<ItemStack>>, Supplier<ItemStack> {
    private final List<Consumer<List<Item>>> extensions = new ArrayList<>();
    private List<Item> items = List.of();
    private Supplier<ItemStack> icon;

    /** 物品登记结束后提供内容 */
    void load(Supplier<ItemStack> icon, List<Item> items) {
        this.icon = icon;
        this.items = items;
    }

    /** 附加物品按模块的登记顺序追加，本体清单保持不变 */
    void extend(Consumer<List<Item>> append) {
        extensions.add(append);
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
        if (extensions.isEmpty()) {
            return;
        }
        List<Item> extra = new ArrayList<>();
        for (Consumer<List<Item>> append : extensions) {
            append.accept(extra);
        }
        for (Item item : extra) {
            entries.add(new ItemStack(item));
        }
    }
}
