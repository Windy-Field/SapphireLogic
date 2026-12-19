package dev.sapphirelogic.tools.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 有序配方用字符表示原料，用空格表示空槽 */
public final class ShapedRecipe extends CraftingRecipe {
    private final List<String> rows = new ArrayList<>();
    private final LinkedHashMap<String, String> keys = new LinkedHashMap<>();

    /** 保存有序配方的产物和数量 */
    public ShapedRecipe(String name, String result, int count) {
        super(name, result, count);
    }

    /** 从上到下添加一排格子，所有行等宽，最多三行三列 */
    public void row(String pattern) {
        if (pattern.isEmpty() || pattern.length() > SIDE || rows.size() >= SIDE) {
            throw new IllegalArgumentException(name + " 的图案必须在 1×1 到 3×3 之间");
        }
        if (!rows.isEmpty() && rows.getFirst().length() != pattern.length()) {
            throw new IllegalArgumentException(name + " 的每行必须等宽，空槽请用半角空格补齐");
        }
        rows.add(pattern);
    }

    /** 给图案中的一个字符指定物品，例如 R 对应 sapphire */
    public void key(String symbol, String item) {
        if (symbol.length() != 1 || symbol.isBlank() || keys.containsKey(symbol)) {
            throw new IllegalArgumentException(name + " 需要一个未使用的非空白字符：" + symbol);
        }
        keys.put(symbol, item);
    }

    /** 使用第一个声明的材料作为配方书解锁条件 */
    @Override
    public String unlockItem() {
        return keys.firstEntry().getValue();
    }

    /** 检查每个图案字符都有对应材料，且每种材料都实际用到 */
    @Override
    protected void validate() {
        String pattern = String.join("", rows);
        if (pattern.isBlank()) {
            throw new IllegalArgumentException(name + " 需要至少一个有原料的格子");
        }
        for (int index = 0; index < pattern.length(); index = index + 1) {
            String symbol = String.valueOf(pattern.charAt(index));
            if (!symbol.equals(" ") && !keys.containsKey(symbol)) {
                throw new IllegalArgumentException(name + " 没有用 key 指定字符 " + symbol + " 的材料");
            }
        }
        for (String symbol : keys.keySet()) {
            if (!pattern.contains(symbol)) {
                throw new IllegalArgumentException(name + " 图案未使用材料符号 " + symbol);
            }
        }
    }

    /** 输出有序配方的图案和符号表 */
    @Override
    protected void writeIngredients(Map<String, Object> fields, RecipeItems items) {
        Map<String, String> resolved = new LinkedHashMap<>();
        for (String symbol : keys.keySet()) {
            String id = items.resolveIngredient(name, keys.get(symbol));
            resolved.put(symbol, id);
        }
        fields.put("type", "minecraft:crafting_shaped");
        fields.put("pattern", List.copyOf(rows));
        fields.put("key", resolved);
    }
}
