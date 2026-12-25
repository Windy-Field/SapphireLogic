package dev.sapphirelogic.tools.recipe.cooking;

/** 高炉沿用熔炉的材料、时间、经验与解锁规则 */
public final class BlastingRecipe extends SmeltingRecipe {
    /** 传入配方名、产物 ID 和产量 */
    public BlastingRecipe(String name, String result, int count) {
        super(name, result, count);
        cookingTime(100);
    }

    /** 使用原版高炉的匹配方式 */
    @Override
    protected String type() {
        return "minecraft:blasting";
    }
}
