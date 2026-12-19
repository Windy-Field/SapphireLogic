package dev.sapphirelogic.tools.block;

/** 每个方块模块负责一组方块，无需修改其他模块 */
public interface BlockModule {
    /** 把本模块的方块和方块物品设置填入共享清单 */
    void define(BlockCatalog blocks);
}
