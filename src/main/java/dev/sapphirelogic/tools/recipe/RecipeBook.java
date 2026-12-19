package dev.sapphirelogic.tools.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 统一登记配方和检查重名，具体材料规则交给每种配方自己处理 */
public final class RecipeBook {
    private final RecipeItems items;
    private final Map<String, Recipe> recipes = new LinkedHashMap<>();

    /** 只有物品清单时，不额外指定方块分类 */
    public RecipeBook(String namespace, Set<String> localItems) {
        this(new RecipeItems(namespace, localItems, Set.of()));
    }

    /** 传入共用的物品查询工具，供生成配方时补全 ID */
    public RecipeBook(RecipeItems items) {
        this.items = items;
    }

    /** 【通用入口】任何 Recipe 子类都可以登记，配方名不能重复 */
    public void add(Recipe recipe) {
        if (recipes.containsKey(recipe.name)) {
            throw new IllegalArgumentException("配方名重复：" + recipe.name + "，请检查是否有多个模块登记了同一个名称");
        }
        recipes.put(recipe.name, recipe);
    }

    /** 在写文件前生成所有配方的数据，任何一条校验失败都会停止构建 */
    public List<RecipeData> getAll() {
        List<RecipeData> results = new ArrayList<>();
        for (Recipe recipe : recipes.values()) {
            RecipeData result = recipe.build(items);
            if (!recipe.name.equals(result.name)) {
                throw new IllegalArgumentException(recipe.name + " 生成的文件名与登记名称不一致");
            }
            results.add(result);
        }
        return List.copyOf(results);
    }
}
