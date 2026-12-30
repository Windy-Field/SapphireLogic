package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;

/** 四位接线柱和两端的编译码器放在同一组，基础版也能搭出完整线路 */
public final class SignalPostBlocks implements BlockModule {
    public static final String ID = "signal_post";

    /** 接线柱只向接头传值，铜壳不能给相邻红石充能 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition post = blocks.add(ID + ".png", "四位接线柱", "Four-Bit Signal Post");
        post.item.inSection(CreativeSection.CONNECTIONS, 5);
        post.item.lore("接在编译码器底部，逐格传递四位信号", "Link the undersides of two codecs, one post at a time");
        post.item.lore("持粉点击末端，依次切换输入、输出和普通接头", "Use dust on an end to cycle input, output and bus");
        post.item.lore("空手点空面转向，潜行右键读数", "Empty hand to turn · Sneak-use to read");
        post.strength(0.6F, 1.5F);
        post.metalSound();
        post.noOcclusion();
        post.noRedstoneConduction();
        post.breaksWhenPushed();
        post.createWith(new SignalPost.Factory());
    }
}
