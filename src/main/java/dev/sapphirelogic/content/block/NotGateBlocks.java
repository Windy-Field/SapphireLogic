package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.recipe.NotGateRecipes;
import dev.sapphirelogic.tools.logic.GateModule;

/** 非门使用装配台配方中的运算和注册名 */
public final class NotGateBlocks extends GateModule {
    /** 设置创造栏和背包中显示的中英文名称 */
    public NotGateBlocks() {
        super("非门", "NOT Gate", NotGateRecipes.assembly(), 10);
    }
}
