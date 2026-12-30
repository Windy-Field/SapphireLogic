package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Market;
import dev.sapphirelogic.resonance.tools.creature.ValeMerchant;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** 河湾渔夫在码头的木桶边收鱼，出售渔具和熟食 */
public final class RiverFisher extends ValeMerchant {
    private static final Family FAMILY = new Family("river_fisher", 0.6F, 1.95F, 1.62F);

    /** 原版职业负责寻找工作台和执行日常作息 */
    public RiverFisher(EntityType<RiverFisher> type, Level level) {
        super(type, level, VillagerProfession.FISHERMAN);
    }

    /** 收购价按一颗蓝宝石折算，最后一项是补货前的交易上限 */
    @Override
    protected void stock(Market market) {
        market.buy(Items.COD, 8, 7);
        market.buy(Items.SALMON, 6, 6);
        market.sell(1, "minecraft:cooked_cod", 4, 6);
        market.sell(2, "minecraft:fishing_rod", 1, 3);
        market.sell(2, "minecraft:spruce_boat", 1, 3);
        market.sell(3, "minecraft:bucket", 1, 2);
    }

    /** 由回声谷的物种清单注册 */
    public static void register() {
        FAMILY.villager(RiverFisher::new);
    }
}
