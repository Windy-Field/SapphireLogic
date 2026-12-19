package dev.sapphirelogic.tools.recipe;

/** 所有配方都要提供文件名，并能根据物品信息生成自己的数据 */
public abstract class Recipe {
    public final String name;

    /** 配方名将用作文件名，在这里统一防止空名称和路径越界 */
    protected Recipe(String name) {
        if (!name.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException("配方名请使用小写英文字母、数字、短横线和下划线：" + name);
        }
        this.name = name;
    }

    /** 由各类配方检查材料并生成 JSON 字段和解锁条件 */
    public abstract RecipeData build(RecipeItems items);
}
