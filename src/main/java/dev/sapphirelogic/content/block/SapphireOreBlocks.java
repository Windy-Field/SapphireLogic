package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.ore.DustOreModule;

/** 普通矿石和深层矿石共用一套掉落物和粒子颜色 */
public final class SapphireOreBlocks extends DustOreModule {
    /** 材料名决定矿石 ID、贴图名和通用标签 */
    public SapphireOreBlocks() {
        super("sapphire", "蓝晶", "Sapphire", "sapphire_dust", 0xFF2180FF);
    }
}
