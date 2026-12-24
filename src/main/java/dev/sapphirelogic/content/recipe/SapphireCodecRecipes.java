package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.block.SapphireCodecBlocks;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import dev.sapphirelogic.tools.workbench.SignalTable;
import dev.sapphirelogic.tools.converter.SignalBits;

import java.util.ArrayList;
import java.util.List;

/** 四位编译码器的四个侧面和底面各需要一个触点 */
public final class SapphireCodecRecipes implements AssemblyRecipe {
    /** 使用与逻辑门相同的材料槽，切换页面不会移动原料 */
    @Override
    public WorkbenchPlan assembly() {
        WorkbenchPlan plan = new WorkbenchPlan(SapphireCodecBlocks.ID, conversionTable());
        plan.require("sapphire_dust", 4);
        plan.require("copper_wire", 4);
        plan.require("sapphire_contact", 5);
        return plan;
    }

    /** 从最高位到最低位排列，编码和译码共用这十六行 */
    private SignalTable conversionTable() {
        List<Integer> weights = List.of(8, 4, 2, 1);
        List<String> columns = new ArrayList<>();
        columns.add("redstone");
        for (int weight : weights) {
            columns.add(Integer.toString(weight));
        }
        SignalTable table = new SignalTable(columns);
        for (int value = 0; value <= SignalBits.MAX; value = value + 1) {
            List<String> row = new ArrayList<>();
            row.add(Integer.toString(value));
            for (int weight : weights) {
                boolean powered = SignalBits.active(value, weight);
                row.add(SignalTable.bit(powered));
            }
            table.addRow(row);
        }
        return table;
    }
}
