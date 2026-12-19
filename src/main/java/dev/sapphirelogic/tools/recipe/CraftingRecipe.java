package dev.sapphirelogic.tools.recipe;

/** 工作台的两种配方共用九宫格限制和建筑方块分类 */
public abstract class CraftingRecipe extends SingleResultRecipe {
    protected static final int SIDE = 3;
    protected static final int SLOTS = SIDE * SIDE;

    /** 记录工作台配方的名称和产物 */
    protected CraftingRecipe(String name, String result, int count) {
        super(name, result, count);
    }

    /** 让合成出的方块显示在工作台的建筑分类中 */
    @Override
    protected final String blockCategory() {
        return "building";
    }
}
