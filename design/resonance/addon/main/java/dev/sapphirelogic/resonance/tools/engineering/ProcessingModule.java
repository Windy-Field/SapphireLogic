package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 把材料和加工规则登记在所属机型中，同种机器共用一张只读加工表 */
public abstract class ProcessingModule extends MachineModule {
    private static final List<ProcessingModule> machines = new ArrayList<>();
    protected final ProcessTable processes = new ProcessTable();

    /** 机型的名称与配方由具体模块提供 */
    protected ProcessingModule(String id, String chinese, String english, int order) {
        super(id, chinese, english, order);
    }

    /** 材料注册完成后，才能从注册表取得产物 */
    @Override
    public final void bind() {
        super.bind();
        processing(processes);
        machines.add(this);
    }

    /** 只公布完成注册的实例，避免查看器再次创建模块时拿到空表 */
    public static List<ProcessingModule> registered() {
        return List.copyOf(machines);
    }

    /** 查询当前机型实际运行的加工步骤 */
    public final List<ProcessTable.Step> steps() {
        return processes.steps();
    }

    /** 从当前数据包展开原料，只展示这台机器确实接受的物品 */
    public final List<ItemStack> inputs(ProcessTable.Step step) {
        return processes.inputs(step);
    }

    /** 机器输入标签、每批产量与时长 */
    protected abstract void processing(ProcessTable table);
}
