package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.SignalBridgeBlocks;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import dev.sapphirelogic.tools.workbench.SignalTable;
import dev.sapphirelogic.tools.converter.SignalBits;

import java.util.List;

/** 单比特转换器有一个红石触点和一个蓝晶触点 */
public final class SignalBridgeRecipes implements AssemblyRecipe {
    /** 按蓝晶粉、精铜丝、触点的顺序设置用量 */
    @Override
    public WorkbenchPlan assembly() {
        WorkbenchPlan plan = new WorkbenchPlan(SignalBridgeBlocks.ID, conversionTable());
        plan.require("sapphire_dust", 2);
        plan.require("copper_wire", 2);
        plan.require("sapphire_contact", 2);
        return plan;
    }

    /** 同一个蓝晶高电平在两个方向对应的红石强度不同，用箭头标明转换方向 */
    private SignalTable conversionTable() {
        String maximum = Integer.toString(SignalBits.MAX);
        SignalTable table = new SignalTable(List.of("redstone", "", "sapphire"));
        table.addRow(List.of("0", "→", "0"));
        table.addRow(List.of("1–" + maximum, "→", "1"));
        table.addRow(List.of("0", "←", "0"));
        table.addRow(List.of(maximum, "←", "1"));
        return table;
    }
}
