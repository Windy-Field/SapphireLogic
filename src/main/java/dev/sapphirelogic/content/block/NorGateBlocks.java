package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.recipe.NorGateRecipes;
import dev.sapphirelogic.tools.logic.GateModule;

/** 或非门使用装配台配方中的运算和注册名 */
public final class NorGateBlocks extends GateModule {
    /** 设置创造栏和背包中显示的中英文名称 */
    public NorGateBlocks() {
        super("或非门", "NOR Gate", NorGateRecipes.assembly(), 50);
    }
}
