package dev.sapphirelogic.resonance.tools.viewer;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.engineering.ProcessTable;
import dev.sapphirelogic.resonance.tools.engineering.ProcessingModule;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 把一台机器真实的原料、产量和时序转成通用展示页 */
final class MachinePages {
    private static final String PREFIX = "works.sapphirelogic_resonance.";
    private final ProcessingModule machine;
    final ViewerGroup group;

    /** 分类用机型编号，工作站物品使用完整的谐振界注册名 */
    MachinePages(ProcessingModule machine) {
        this.machine = machine;
        String station = ValleyBlocks.id(machine.id).toString();
        group = new ViewerGroup(machine.id, station, this::load);
    }

    /** 机器的每种加工方式只有一页，允许替代的材料在同一个槽内轮换 */
    private List<ViewerRecipe> load() {
        List<ViewerRecipe> pages = new ArrayList<>();
        for (ProcessTable.Step step : machine.steps()) {
            List<ItemStack> inputs = machine.inputs(step);
            if (inputs.isEmpty()) {
                continue;
            }
            String name = step.input().location().getPath();
            ItemStack output = new ItemStack(step.result(), step.count());
            ViewerRecipe page = new ViewerRecipe(group, name, output, instruction(step));
            page.add(1, 1, inputs);
            pages.add(page);
        }
        return pages;
    }

    /** 磨制显示总用时，谐振显示单个周期的节拍和需要连续匹配的次数 */
    private Component instruction(ProcessTable.Step step) {
        int high = step.highTicks();
        if (high == 0) {
            return Component.translatable(PREFIX + "mill_recipe", step.ticks());
        }
        int low = step.ticks() - high;
        if (high == low) {
            return Component.translatable(PREFIX + "pulse_recipe", step.ticks(), ProcessTable.PULSE_CYCLES);
        }
        return Component.translatable(PREFIX + "pattern_recipe", high, low, ProcessTable.PULSE_CYCLES);
    }
}
