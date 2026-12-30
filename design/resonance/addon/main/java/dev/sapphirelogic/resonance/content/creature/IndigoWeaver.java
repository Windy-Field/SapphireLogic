package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Market;
import dev.sapphirelogic.resonance.tools.creature.ValeMerchant;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** 染坊织工使用织布机，收购原毛与线，出售蓝色织物 */
public final class IndigoWeaver extends ValeMerchant {
    private static final Family FAMILY = new Family("indigo_weaver", 0.6F, 1.95F, 1.62F);

    /** 原版职业负责寻找工作台和执行日常作息 */
    public IndigoWeaver(EntityType<IndigoWeaver> type, Level level) {
        super(type, level, VillagerProfession.SHEPHERD);
    }

    /** 收购价按一颗蓝宝石折算，最后一项是补货前的交易上限 */
    @Override
    protected void stock(Market market) {
        market.buy(Items.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE), 12, 7);
        market.buy(Items.STRING, 18, 6);
        market.sell(1, "minecraft:cyan_wool", 4, 8);
        market.sell(1, "minecraft:blue_carpet", 8, 6);
        market.sell(2, "minecraft:blue_banner", 1, 4);
        market.sell(3, "minecraft:light_blue_bed", 1, 3);
    }

    /** 由回声谷的物种清单注册 */
    public static void register() {
        FAMILY.villager(IndigoWeaver::new);
    }
}
