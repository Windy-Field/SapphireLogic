package dev.rubylogic.content.tag;

import dev.rubylogic.tools.tag.TagCatalog;
import dev.rubylogic.tools.tag.TagModule;

/** 红晶系列在其他模组中的材料分类 */
public final class RubyTags implements TagModule {
    /** 第一个参数是材料分类名，第二个参数是本模组注册过的名称 */
    @Override
    public void define(TagCatalog tags) {
        tags.gem("ruby", "ruby");

        // 同时登记背包里的方块物品和世界中放置的方块
        tags.storageBlock("ruby", "ruby_block");
    }
}
