package dev.sapphirelogic.tools.recipe;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** 统一处理配方产物和解锁条件，具体配方只需填写自己的材料和规则 */
public abstract class SingleResultRecipe extends Recipe {
    private static final int MAX_RESULT = 99;

    private final String result;
    private final int count;

    /** 保存配方名、产物 ID 和数量，产物数量范围与原版物品堆模板一致 */
    protected SingleResultRecipe(String name, String result, int count) {
        super(name);
        if (count < 1 || count > MAX_RESULT) {
            throw new IllegalArgumentException(name + " 的产物数量必须在 1 到 " + MAX_RESULT + " 之间");
        }
        this.result = result;
        this.count = count;
    }

    /** 先检查配方，再补全物品 ID，最后生成两份文件所需的数据 */
    @Override
    public final RecipeData build(RecipeItems items) {
        validate();
        String output = items.resolve(name, result);
        String unlock = items.resolveIngredient(name, unlockItem());
        Map<String, Object> fields = new LinkedHashMap<>();
        writeIngredients(fields, items);
        // 固定产物字段的写入顺序，避免相同配方在两次构建中生成不同的 JSON
        Map<String, Object> product = new LinkedHashMap<>();
        product.put("id", output);
        product.put("count", count);
        fields.put("result", Collections.unmodifiableMap(product));
        if (items.isBlock(output)) {
            fields.put("category", blockCategory());
        }
        return new RecipeData(name, unlock, fields);
    }

    /** 返回获取后能解锁配方的第一种材料 */
    protected abstract String unlockItem();

    /** 检查配方是否完整 */
    protected abstract void validate();

    /** 子类向字段表中写入类型和材料，通过 items 解析物品名 */
    protected abstract void writeIngredients(Map<String, Object> fields, RecipeItems items);

    /** 返回当前设备用于方块产物的配方书分类 */
    protected abstract String blockCategory();
}
