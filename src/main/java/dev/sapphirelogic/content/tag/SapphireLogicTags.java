package dev.sapphirelogic.content.tag;

import dev.sapphirelogic.tools.tag.TagCatalog;
import dev.sapphirelogic.tools.tag.TagModule;

/** 蓝晶电路中可以和其他模组共用的材料分类 */
public final class SapphireLogicTags implements TagModule {
    /** 分别登记粉末和金属丝，蓝晶粉不加入原版红石粉的分类 */
    @Override
    public void define(TagCatalog tags) {
        tags.item("c:dusts", "sapphire_dust");
        tags.item("c:dusts/sapphire", "sapphire_dust");

        tags.item("c:wires", "copper_wire");
        tags.item("c:wires/copper", "copper_wire");
        tags.registeredBlock("minecraft:mineable/pickaxe", "sapphirelogic_resonance:tape_reader");
    }
}
