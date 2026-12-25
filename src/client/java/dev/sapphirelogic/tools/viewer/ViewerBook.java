package dev.sapphirelogic.tools.viewer;

import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.logic.GatePrograms;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 三种查看器都从正在使用的装配清单和配方管理器读取数据 */
public final class ViewerBook {
    /** 每次查看器重新加载时重新收集，不跨世界保存客户端数据 */
    public static List<ViewerRecipe> load() {
        List<ViewerRecipe> recipes = new ArrayList<>();
        Set<String> products = new HashSet<>();
        for (WorkbenchPlan plan : AssemblyRecipe.load()) {
            // 备用编码指向同一种门，只需要展示一次
            if (products.add(plan.result)) {
                recipes.add(assembly(plan));
            }
        }
        recipes.addAll(ViewerPlatform.alternatives());
        return recipes;
    }

    /** 从左到右对应装配台从上到下的三个原料槽 */
    private static ViewerRecipe assembly(WorkbenchPlan plan) {
        ItemStack product = WorkbenchMenu.product(plan);
        ViewerRecipe page = new ViewerRecipe(ViewerGroup.ASSEMBLY, plan.result, product, instruction(plan));
        int column = 0;
        for (WorkbenchPlan.Material material : plan.materials()) {
            ItemStack input = WorkbenchMenu.stack(material.item, material.count);
            page.add(column, 1, List.of(input));
            column = column + 1;
        }
        return page;
    }

    /** 双输入门显示选门拉杆的位置，其他设备使用装配台已有的操作 */
    private static Component instruction(WorkbenchPlan plan) {
        if (!(plan instanceof GatePlan)) {
            return Component.translatable("sapphirelogic.viewer.select");
        }
        GatePlan gate = (GatePlan) plan;
        if (gate.selection == GatePrograms.INVERTER) {
            return Component.translatable("sapphirelogic.bench.to_not");
        }
        boolean[] switches = GatePrograms.positions(gate.selection);
        return Component.translatable("sapphirelogic.viewer.code",
                bit(switches[0]), bit(switches[1]), bit(switches[2]));
    }

    /** 将装配台的布尔开关显示为 0 或 1 */
    private static String bit(boolean on) {
        if (on) {
            return "1";
        }
        return "0";
    }
}
