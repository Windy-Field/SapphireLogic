package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.SapphireCodecBlocks;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;

/** 四位编译码器的四个侧面和底面各需要一个触点 */
public final class SapphireCodecRecipes implements AssemblyRecipe {
    /** 使用与逻辑门相同的材料槽，切换页面不会移动原料 */
    @Override
    public WorkbenchPlan assembly() {
        WorkbenchPlan plan = new WorkbenchPlan(SapphireCodecBlocks.ID);
        plan.require("sapphire_dust", 4);
        plan.require("copper_wire", 4);
        plan.require("sapphire_contact", 5);
        return plan;
    }
}
