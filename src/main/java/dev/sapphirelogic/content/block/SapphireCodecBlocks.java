package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.converter.SapphireCodec;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;

/** 四位蓝晶编译码器的方块和背包配置 */
public final class SapphireCodecBlocks implements BlockModule {
    public static final String ID = "sapphire_codec";

    /** 完整金属外壳不能作为红石导体，避免底部输入串到侧面 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition codec = blocks.add(ID + ".png", "蓝晶编译码器", "Sapphire Codec");
        codec.item.inSection(CreativeSection.CONNECTIONS, 20);
        codec.item.lore("底接红石或接线柱，右键切换方向", "Redstone or post below · Use to reverse");
        codec.item.lore("前 8 · 右 1 · 后 2 · 左 4", "Front 8 · Right 1 · Back 2 · Left 4");
        codec.strength(2.5F, 6.0F);
        codec.metalSound();
        codec.noRedstoneConduction();
        codec.pistonProof();
        codec.createWith(new SapphireCodec.Factory());
    }
}
