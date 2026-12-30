package dev.sapphirelogic.tools.item;

import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 物品和方块物品共用一份顺序表，每件物品只进入自己的栏目 */
public final class CreativeTabOrder {
    private final Map<Item, ItemDefinition> definitions = new LinkedHashMap<>();

    /** 相同物品只登记一次，同组同序号时保留登记顺序 */
    public void add(ItemDefinition definition, Item item) {
        definitions.put(item, definition);
    }

    /** 根据所属栏目筛选清单，组合版可以把植物和机器追加到对应栏目 */
    public List<Item> ordered(CreativeCategory category) {
        List<Item> items = new ArrayList<>();
        for (Map.Entry<Item, ItemDefinition> entry : definitions.entrySet()) {
            if (entry.getValue().category() == category) {
                items.add(entry.getKey());
            }
        }
        items.sort(this::compare);
        return List.copyOf(items);
    }

    /** 注册本模组自己的三个栏目，其他模组和原版的栏目保持原状 */
    public void register() {
        for (CreativeCategory category : CreativeCategory.values()) {
            List<Item> items = ordered(category);
            if (!items.isEmpty()) {
                Item icon = findIcon(category, items);
                CreativePlatform.register(category, icon::getDefaultInstance, items);
            }
        }
    }

    /** 未配置图标时使用栏内第一项 */
    private Item findIcon(CreativeCategory category, List<Item> items) {
        for (Item item : items) {
            if (definitions.get(item).id.equals(category.icon)) {
                return item;
            }
        }
        return items.get(0);
    }

    /** 先按分组再看组内序号 */
    private int compare(Item first, Item second) {
        return definitions.get(first).comparePosition(definitions.get(second));
    }
}
