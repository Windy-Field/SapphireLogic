package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.tools.logic.GatePrograms;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/** 额外的装配页按产物独立登记，复用装配台的三种材料 */
public interface AssemblyRecipe {
    /** 返回本页的产物和材料数量 */
    WorkbenchPlan assembly();

    /** 先保留全部选门编码，再按构建时生成的索引添加其他设备 */
    static List<WorkbenchPlan> load() {
        List<WorkbenchPlan> plans = new ArrayList<>(GatePrograms.load());
        ClassLoader loader = AssemblyRecipe.class.getClassLoader();
        for (AssemblyRecipe recipe : ServiceLoader.load(AssemblyRecipe.class, loader)) {
            WorkbenchPlan plan = recipe.assembly();
            for (WorkbenchPlan existing : plans) {
                if (existing.result.equals(plan.result)) {
                    throw new IllegalArgumentException("装配产物重复 " + plan.result);
                }
            }
            plans.add(plan);
        }
        return List.copyOf(plans);
    }
}
