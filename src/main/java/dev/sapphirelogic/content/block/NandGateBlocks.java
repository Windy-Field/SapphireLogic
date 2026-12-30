package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.recipe.NandGateRecipes;
import dev.sapphirelogic.tools.logic.GateModule;

/** 与非门使用装配台配方中的运算和注册名 */
public final class NandGateBlocks extends GateModule {
    /** 设置创造栏和背包中显示的中英文名称 */
    public NandGateBlocks() {
        super("与非门", "NAND Gate", NandGateRecipes.assembly(), 30);
    }
}
