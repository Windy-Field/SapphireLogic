package dev.sapphirelogic.tools.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 无序配方只关心各个格子里用什么材料，不限制位置 */
public final class ShapelessRecipe extends CraftingRecipe {
    private final List<String> ingredients = new ArrayList<>();

    /** 保存无序配方的产物和数量 */
    public ShapelessRecipe(String name, String result, int count) {
        super(name, result, count);
    }

    /** 添加占一个格子的材料 */
    public void add(String item) {
        add(item, 1);
    }

    /** 添加占多个格子的同种材料，每个格子消耗一件 */
    public void add(String item, int slots) {
        if (slots < 1 || slots > SLOTS - ingredients.size()) {
            throw new IllegalArgumentException(name + " 的原料格数必须为正数，总共不能超过九格");
        }
        for (int index = 0; index < slots; index = index + 1) {
            ingredients.add(item);
        }
    }

    /** 使用第一个添加的材料作为配方书解锁条件 */
    @Override
    public String unlockItem() {
        return ingredients.getFirst();
    }

    /** 拒绝没有材料的配方 */
    @Override
    protected void validate() {
        if (ingredients.isEmpty()) {
            throw new IllegalArgumentException(name + " 至少要添加一种材料");
        }
    }

    /** 输出无序配方的材料列表 */
    @Override
    protected void writeIngredients(Map<String, Object> fields, RecipeItems items) {
        List<String> resolved = new ArrayList<>();
        for (String ingredient : ingredients) {
            resolved.add(items.resolveIngredient(name, ingredient));
        }
        fields.put("type", "minecraft:crafting_shapeless");
        fields.put("ingredients", resolved);
    }
}
