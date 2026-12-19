package dev.sapphirelogic.tools.recipe;

import dev.sapphirelogic.tools.tag.TagCatalog;

import java.util.Set;

/** 为各类配方查询物品 ID 和方块分类，不负责创建或登记配方 */
public final class RecipeItems {
    private final String namespace;
    private final Set<String> items;
    private final Set<String> blocks;

    /** 接收模组 ID、所有本地物品名和其中的方块物品名 */
    public RecipeItems(String namespace, Set<String> items, Set<String> blocks) {
        this.namespace = namespace;
        this.items = Set.copyOf(items);
        this.blocks = Set.copyOf(blocks);
    }

    /** 原料和解锁条件可以使用标签，产物仍必须是一个确定的物品 */
    public String resolveIngredient(String recipeName, String ingredient) {
        if (ingredient.startsWith("#")) {
            TagCatalog.validate(ingredient.substring(1));
            return ingredient;
        }
        return resolve(recipeName, ingredient);
    }

    /** 补全本模组的物品 ID，报错时指出具体配方 */
    public String resolve(String recipeName, String item) {
        if (!item.matches("([a-z0-9_.-]+:)?[a-z0-9_.-]+(/[a-z0-9_.-]+)*")) {
            throw new IllegalArgumentException(recipeName + " 的物品 ID 格式错误：" + item);
        }
        String prefix = namespace + ":";
        String id = item;
        if (!item.contains(":")) {
            id = prefix + item;
        }
        if (id.startsWith(prefix) && !items.contains(id.substring(prefix.length()))) {
            throw new IllegalArgumentException(recipeName + " 引用了未登记的物品 " + id + "，原版物品请加 minecraft: 前缀");
        }
        return id;
    }

    /** 根据完整 ID 判断产物是否属于本模组的方块 */
    public boolean isBlock(String id) {
        String prefix = namespace + ":";
        return id.startsWith(prefix) && blocks.contains(id.substring(prefix.length()));
    }
}
