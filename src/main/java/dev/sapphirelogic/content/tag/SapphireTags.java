package dev.sapphirelogic.content.tag;

import dev.sapphirelogic.tools.tag.TagCatalog;
import dev.sapphirelogic.tools.tag.TagModule;

/** 蓝晶系列在其他模组中的材料分类 */
public final class SapphireTags implements TagModule {
    /** 第一个参数是材料分类名，第二个参数是本模组注册过的名称 */
    @Override
    public void define(TagCatalog tags) {
        tags.gem("sapphire", "sapphire");

        // 同时登记背包里的方块物品和世界中放置的方块
        tags.storageBlock("sapphire", "sapphire_block");
    }
}
