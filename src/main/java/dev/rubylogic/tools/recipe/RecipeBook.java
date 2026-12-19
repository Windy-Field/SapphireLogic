package dev.rubylogic.tools.recipe;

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
            throw new IllegalArgumentException("配方名重复：" + recipe.name + "，请检查是否同时使用了 storageOf");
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

    /** 保留已有的工作台写法，创建有序配方并通过同一个入口登记 */
    public ShapedRecipe shaped(String name, String result, int count) {
        ShapedRecipe recipe = new ShapedRecipe(name, result, count);
        add(recipe);
        return recipe;
    }

    /** 创建无序配方并登记，返回的对象供继续添加材料 */
    public ShapelessRecipe shapeless(String name, String result, int count) {
        ShapelessRecipe recipe = new ShapelessRecipe(name, result, count);
        add(recipe);
        return recipe;
    }

    /** 为 storageOf 方块沿用工作台的九合一和拆解配方 */
    public void storage(String block, String item) {
        ShapedRecipe pack = shaped(block, block, 1);
        for (int row = 0; row < CraftingRecipe.SIDE; row = row + 1) {
            pack.row("###");
        }
        pack.key("#", item);
        ShapelessRecipe unpack = shapeless(item + "_from_" + block, item, CraftingRecipe.SLOTS);
        unpack.add(block);
    }
}
