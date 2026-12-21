package dev.sapphirelogic.tools.logic;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/** 每种门只提供名称和装配配方，共用底板、创造栏位置和接线规则 */
public abstract class GateModule implements BlockModule {
    private final String chinese;
    private final String english;
    private final GatePlan plan;

    /** 配方的成品名同时决定方块和贴图的名称 */
    protected GateModule(String chinese, String english, GatePlan plan) {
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

    /** 把每种逻辑门放在中继器旁边，背包说明与实际输入方向保持一致 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition gate = blocks.add(plan.result + ".png", chinese, english);
        gate.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:repeater");
        if (plan.logic.inputCount() == 1) {
            gate.item.lore("后方输入，前方输出，直接铺蓝晶粉", "Dust only: rear input, front output.");
        } else {
            gate.item.lore("左右输入可接线，前方直接接蓝晶粉", "Wire the side inputs. Place dust in front for output.");
        }
        gate.strength(0.2F, 0.5F);
        gate.noOcclusion();
        gate.noRedstoneConduction();
        gate.breaksWhenPushed();
        gate.createWith(new GateFactory(plan.logic));
    }
}
