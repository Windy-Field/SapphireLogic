package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.recipe.OrGateRecipes;
import dev.sapphirelogic.tools.logic.GateModule;

/** 或门使用装配台配方中的运算和注册名 */
public final class OrGateBlocks extends GateModule {
    /** 设置创造栏和背包中显示的中英文名称 */
    public OrGateBlocks() {
        super("或门", "OR Gate", OrGateRecipes.assembly(), 40);
    }
}
