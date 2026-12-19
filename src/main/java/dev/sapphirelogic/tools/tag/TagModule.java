package dev.sapphirelogic.tools.tag;

/** 每组材料可以单独定义自己的标签，构建时自动发现这些模块 */
public interface TagModule {
    /** 把本组物品和方块加入指定标签，同一个标签可以由多组材料共同补充 */
    void define(TagCatalog tags);
}
