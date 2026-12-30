package dev.sapphirelogic.tools.logic;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/** 每种门分别设置名称、配方和显示顺序，底板与接线规则共用 */
public abstract class GateModule implements BlockModule {
    private final String chinese;
    private final String english;
    private final GatePlan plan;
    private final int order;

    /** 配方的成品名同时决定方块和贴图的名称 */
    protected GateModule(String chinese, String english, GatePlan plan) {
        this(chinese, english, plan, Integer.MAX_VALUE);
    }

    /** 单独设置创造栏顺序，让输出相反的一对门放在一起，装配台仍按原顺序工作 */
    protected GateModule(String chinese, String english, GatePlan plan, int order) {
        this.order = order;
        this.chinese = chinese;
        this.english = english;
        this.plan = plan;
    }

    /** 装配台和资源生成器按同一份服务索引读取全部逻辑门 */
    public static List<GatePlan> plans() {
        List<GatePlan> plans = new ArrayList<>();
        ClassLoader loader = GateModule.class.getClassLoader();
        for (GateModule module : ServiceLoader.load(GateModule.class, loader)) {
            plans.add(module.plan);
        }
        return List.copyOf(plans);
    }

    /** 把所有逻辑门放在一起，背包说明与实际输入方向保持一致 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition gate = blocks.add(plan.result + ".png", chinese, english);
        gate.item.inSection(CreativeSection.GATES, order);
        if (plan.logic.inputCount() == 1) {
            gate.item.lore("蓝晶粉后接输入，前接输出", "Sapphire dust · In at back, out at front");
        } else {
            gate.item.lore("左右输入可接线，前方直接接蓝晶粉", "Side inputs · Sapphire dust output in front");
        }
        gate.strength(0.2F, 0.5F);
        gate.noOcclusion();
        gate.noRedstoneConduction();
        gate.breaksWhenPushed();
        gate.createWith(new GateFactory(plan.logic));
    }
}
