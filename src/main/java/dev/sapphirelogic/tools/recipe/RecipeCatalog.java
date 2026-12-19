package dev.sapphirelogic.tools.recipe;

import java.util.ServiceLoader;

/** 【可复用】从构建时生成的索引加载配方模块 */
public final class RecipeCatalog {
    /** 让每个模块向同一本配方书登记规则，跨模块也能检查重名 */
    public static void define(RecipeBook book) {
        ClassLoader loader = RecipeModule.class.getClassLoader();
        for (RecipeModule module : ServiceLoader.load(RecipeModule.class, loader)) {
            module.define(book);
        }
    }
}
