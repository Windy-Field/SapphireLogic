package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.recipe.XnorGateRecipes;
import dev.sapphirelogic.tools.logic.GateModule;

/** 同或门使用装配台配方中的运算和注册名 */
public final class XnorGateBlocks extends GateModule {
    /** 设置创造栏和背包中显示的中英文名称 */
    public XnorGateBlocks() {
        super("同或门", "XNOR Gate", XnorGateRecipes.assembly(), 70);
    }
}
