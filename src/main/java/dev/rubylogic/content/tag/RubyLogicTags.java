package dev.rubylogic.content.tag;

import dev.rubylogic.tools.tag.TagCatalog;
import dev.rubylogic.tools.tag.TagModule;

/** 红晶电路中可以和其他模组共用的材料分类 */
public final class RubyLogicTags implements TagModule {
    /** 分别登记粉末和金属丝，红晶粉不加入原版红石粉的分类 */
    @Override
    public void define(TagCatalog tags) {
        tags.item("c:dusts", "ruby_dust");
        tags.item("c:dusts/ruby", "ruby_dust");

        tags.item("c:wires", "copper_wire");
        tags.item("c:wires/copper", "copper_wire");
    }
}
