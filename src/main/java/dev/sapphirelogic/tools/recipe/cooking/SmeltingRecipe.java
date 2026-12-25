package dev.sapphirelogic.tools.recipe.cooking;

import dev.sapphirelogic.tools.recipe.RecipeItems;
import dev.sapphirelogic.tools.recipe.SingleResultRecipe;

import java.util.Map;

/** 熔炉配方只接受一种原料，时间用游戏刻表示 */
public class SmeltingRecipe extends SingleResultRecipe {
    private static final int DEFAULT_TICKS = 200;
    private String ingredient;
    private int ticks = DEFAULT_TICKS;
    private float experience;

    /** 与工作台的顺序相同，先填配方名，再填产物 ID 和产量 */
    public SmeltingRecipe(String name, String result, int count) {
        super(name, result, count);
    }

    /** 指定放进熔炉上格的物品 */
    public void ingredient(String item) {
        ingredient = item;
    }

    /** 指定烧炼一份所需的游戏刻数，正常速度下 200 刻约为 10 秒 */
    public void cookingTime(int ticks) {
        if (ticks < 1) {
            throw new IllegalArgumentException(name + " 的烧炼时间必须大于零");
        }
        this.ticks = ticks;
    }

    /** 设置每次烧炼的经验值，省略时为零 */
    public void experience(float value) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " 的经验值必须是非负数");
        }
        experience = value;
    }

    /** 烧炼前必须指定原料 */
    @Override
    protected void validate() {
        if (ingredient == null || ingredient.isBlank()) {
            throw new IllegalArgumentException(name + " 缺少熔炉原料，请调用 ingredient");
        }
    }

    /** 玩家获得原料时解锁这条配方 */
    @Override
    protected String unlockItem() {
        return ingredient;
    }

    /** 写入熔炉独有的字段，产物和数量由父类统一处理 */
    @Override
    protected void writeIngredients(Map<String, Object> fields, RecipeItems items) {
        String input = items.resolveIngredient(name, ingredient);
        fields.put("type", type());
        fields.put("ingredient", input);
        fields.put("cookingtime", ticks);
        fields.put("experience", experience);
    }

    /** 默认使用熔炉，其他烧炼设备可选择自己的配方类型 */
    protected String type() {
        return "minecraft:smelting";
    }

    /** 原版熔炉用 blocks 表示方块分类 */
    @Override
    protected String blockCategory() {
        return "blocks";
    }
}
