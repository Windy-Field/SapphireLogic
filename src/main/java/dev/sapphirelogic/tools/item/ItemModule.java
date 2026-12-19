package dev.sapphirelogic.tools.item;

/** 每个物品模块负责一组材料，构建工具会自动发现实现这个接口的类 */
public interface ItemModule {
    /** 把本模块的物品和属性填入共享清单 */
    void define(ItemCatalog items);
}
