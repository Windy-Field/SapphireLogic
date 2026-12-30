package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.recipe.XorGateRecipes;
import dev.sapphirelogic.tools.logic.GateModule;

/** 异或门使用装配台配方中的运算和注册名 */
public final class XorGateBlocks extends GateModule {
    /** 设置创造栏和背包中显示的中英文名称 */
    public XorGateBlocks() {
        super("异或门", "XOR Gate", XorGateRecipes.assembly(), 60);
    }
}
