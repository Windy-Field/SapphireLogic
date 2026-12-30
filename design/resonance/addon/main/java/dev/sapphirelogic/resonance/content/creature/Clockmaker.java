package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Market;
import dev.sapphirelogic.resonance.tools.creature.ValeMerchant;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** 校钟师用晶片调音，用青金石给刻度上色 */
public final class Clockmaker extends ValeMerchant {
    private static final Family FAMILY = new Family("clockmaker", 0.62F, 1.88F, 1.58F);

    /** 共用回声谷的交易规则 */
    public Clockmaker(EntityType<Clockmaker> type, Level level) {
        super(type, level, VillagerProfession.TOOLSMITH);
    }

    /** 只收天然原料，出售的零件不能再交回来换宝石 */
    @Override
    protected void stock(Market market) {
        market.buy(Items.AMETHYST_SHARD, 8, 6);
        market.buy(Items.LAPIS_LAZULI, 10, 6);
        market.sell(1, "sapphirelogic:copper_wire", 4, 8);
        market.sell(1, "sapphirelogic:sapphire_contact", 2, 8);
        market.sell(3, "sapphirelogic:sapphire_lamp", 1, 4);
        market.sell(5, "sapphirelogic_resonance:tape_reader", 1, 2);
        market.sell(7, "minecraft:bell", 1, 1);
    }

    /** 由附加模组的居民清单登记 */
    public static void register() {
        FAMILY.villager(Clockmaker::new);
    }
}
