package dev.sapphirelogic.tools.recipe;

import java.util.Map;

/** 一条已完成校验的配方，生成器只需用这些数据写配方和解锁文件 */
public final class RecipeData {
    public final String name;
    public final String unlockItem;
    public final Map<String, Object> fields;

    /** 保存配方文件名、解锁所需物品的完整 ID 和 JSON 字段 */
    public RecipeData(String name, String unlockItem, Map<String, Object> fields) {
        this.name = name;
        this.unlockItem = unlockItem;
        this.fields = fields;
    }
}
