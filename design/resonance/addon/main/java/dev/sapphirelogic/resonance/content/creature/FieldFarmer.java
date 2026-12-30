package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Market;
import dev.sapphirelogic.resonance.tools.creature.ValeMerchant;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** 谷地农夫在堆肥桶附近照管作物，收购多余的蔬菜 */
public final class FieldFarmer extends ValeMerchant {
    private static final Family FAMILY = new Family("field_farmer", 0.6F, 1.95F, 1.62F);

    /** 原版职业负责寻找工作台和执行日常作息 */
    public FieldFarmer(EntityType<FieldFarmer> type, Level level) {
        super(type, level, VillagerProfession.FARMER);
    }

    /** 收购价按一颗蓝宝石折算，最后一项是补货前的交易上限 */
    @Override
    protected void stock(Market market) {
        market.buy(Items.CARROT, 20, 8);
        market.buy(Items.POTATO, 22, 8);
        market.buy(Items.BEETROOT, 15, 6);
        market.sell(1, "minecraft:bone_meal", 5, 6);
        market.sell(1, "minecraft:pumpkin_seeds", 4, 4);
        market.sell(2, "minecraft:golden_carrot", 2, 4);
    }

    /** 由回声谷的物种清单注册 */
    public static void register() {
        FAMILY.villager(FieldFarmer::new);
    }
}
