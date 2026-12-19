package dev.sapphirelogic.tools.item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

/** 【可复用】汇总所有物品模块，按登记顺序保存，统一检查重复 ID 和属性 */
public final class ItemCatalog {
    private final Map<String, ItemDefinition> items = new LinkedHashMap<>();

    /** 读取构建时生成的模块索引，让每个模块填写自己的物品 */
    public static ItemCatalog load() {
        ItemCatalog catalog = new ItemCatalog();
        ClassLoader loader = ItemModule.class.getClassLoader();
        for (ItemModule module : ServiceLoader.load(ItemModule.class, loader)) {
            module.define(catalog);
        }
        return catalog;
    }

    /** 用文件名生成默认显示名称，返回这件物品的设置 */
    public ItemDefinition add(String path) {
        return add(path, "", "");
    }

    /** 使用指定的中文名，英文名从文件名生成 */
    public ItemDefinition add(String path, String chinese) {
        return add(path, chinese, "");
    }

    /** 保存贴图路径和中英文名，返回刚添加的物品记录 */
    public ItemDefinition add(String path, String chinese, String english) {
        ItemDefinition item = new ItemDefinition(path, chinese, english);
        if (items.containsKey(item.id)) {
            throw new IllegalArgumentException("物品 ID 重复，请检查 content/item 中的模块：" + item.id);
        }
        items.put(item.id, item);
        return item;
    }

    /** 所有模块填写完成后检查设置，返回按登记顺序排列的物品 */
    public List<ItemDefinition> getAll() {
        for (ItemDefinition item : items.values()) {
            item.validate();
        }
        return List.copyOf(items.values());
    }
}
