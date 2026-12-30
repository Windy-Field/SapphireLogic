package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.MemoryCellBlocks;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.SignalTable;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;

import java.util.List;

/** 存储单元使用装配台的独立设备页，不占用七种门的拉杆编码 */
public final class MemoryCellRecipes implements AssemblyRecipe {
    /** 四枚触点分别接数据、时钟、复位和输出 */
    @Override
    public WorkbenchPlan assembly() {
        WorkbenchPlan plan = new WorkbenchPlan(MemoryCellBlocks.ID, transitions(), "memory_cell");
        plan.require("sapphire_dust", 2);
        plan.require("copper_wire", 3);
        plan.require("sapphire_contact", 4);
        return plan;
    }

    /** 星号表示任意电平，Q 表示保持原值，复位优先于写入 */
    private SignalTable transitions() {
        SignalTable table = new SignalTable(List.of("D", "CLK", "RST", "Q′"));
        table.addRow(List.of("*", "*", "1", "0"));
        table.addRow(List.of("0", "↑", "0", "0"));
        table.addRow(List.of("1", "↑", "0", "1"));
        table.addRow(List.of("*", "0/1/↓", "0", "Q"));
        return table;
    }
}
