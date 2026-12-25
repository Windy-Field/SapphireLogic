package dev.sapphirelogic.tools.workbench;

import java.util.List;
import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 在游戏注册方块时创建工作台，构建资源时只保存配置 */
public final class WorkbenchFactory implements PlacedBlockFactory {
    private final String id;
    private final List<WorkbenchPlan> plans;
    private final int initial;

    /** 接收工作台注册名和它使用的装配清单 */
    public WorkbenchFactory(String id, WorkbenchPlan plan) {
        this(id, List.of(plan), 0);
    }

    /** 共用槽位的配方只改变消耗数量和成品，避免切换时移动玩家的物品 */
    public WorkbenchFactory(String id, List<? extends WorkbenchPlan> plans, int initial) {
        this.id = id;
        this.plans = List.copyOf(plans);
        this.initial = initial;
        if (initial < 0 || initial >= plans.size()) {
            throw new IllegalArgumentException(id + " 的默认配方不存在");
        }
        checkSlots();
    }

    /** 更换配方时原料留在槽里，所以每个位置都应接受同一种物品 */
    private void checkSlots() {
        WorkbenchPlan firstPlan = plans.getFirst();
        List<WorkbenchPlan.Material> first = firstPlan.materials();
        for (WorkbenchPlan plan : plans) {
            List<WorkbenchPlan.Material> materials = plan.materials();
            if (materials.size() != first.size()) {
                throw new IllegalArgumentException(id + " 的材料槽数量不一致");
            }
            for (int index = 0; index < first.size(); index = index + 1) {
                String item = materials.get(index).item;
                if (!first.get(index).item.equals(item)) {
                    throw new IllegalArgumentException(id + " 的材料槽顺序不一致");
                }
            }
        }
    }

    /** 为这个工作台注册同名菜单 */
    @Override
    public Block create(BlockBehaviour.Properties properties) {
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, id);
        return new WorkbenchBlock(properties, key, plans, initial);
    }
}
