package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.SignalBridgeBlocks;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;

/** 单比特转换器有一个红石触点和一个蓝晶触点 */
public final class SignalBridgeRecipes implements AssemblyRecipe {
    /** 按蓝晶粉、精铜丝、触点的顺序设置用量 */
    @Override
    public WorkbenchPlan assembly() {
        WorkbenchPlan plan = new WorkbenchPlan(SignalBridgeBlocks.ID);
        plan.require("sapphire_dust", 2);
        plan.require("copper_wire", 2);
        plan.require("sapphire_contact", 2);
        return plan;
    }
}
