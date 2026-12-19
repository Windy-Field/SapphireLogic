package dev.sapphirelogic.tools.recipe;

/** 每个配方模块只描述自己负责的配方 */
public interface RecipeModule {
    /** 将本模块的规则登记到共享配方书 */
    void define(RecipeBook book);
}
