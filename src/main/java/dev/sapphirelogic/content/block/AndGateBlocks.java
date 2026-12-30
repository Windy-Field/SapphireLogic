package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.recipe.AndGateRecipes;
import dev.sapphirelogic.tools.logic.GateModule;

/** 与门使用装配台配方中的运算和注册名 */
public final class AndGateBlocks extends GateModule {
    /** 设置创造栏和背包中显示的中英文名称 */
    public AndGateBlocks() {
        super("与门", "AND Gate", AndGateRecipes.assembly(), 20);
    }
}
