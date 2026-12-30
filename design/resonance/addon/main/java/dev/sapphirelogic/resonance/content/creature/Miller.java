package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Market;
import dev.sapphirelogic.resonance.tools.creature.ValeMerchant;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** 磨坊师收购小麦和蜜脾，供应食物与旅途用品 */
public final class Miller extends ValeMerchant {
    private static final Family FAMILY = new Family("miller", 0.62F, 1.88F, 1.58F);

    /** 共用回声谷的交易规则 */
    public Miller(EntityType<Miller> type, Level level) {
        super(type, level, VillagerProfession.FARMER);
    }

    /** 收购栏依次填原料、数量和限次，出售栏依次填售价、商品、数量和限次 */
    @Override
    protected void stock(Market market) {
        market.buy(Items.WHEAT, 18, 8);
        market.buy(Items.HONEYCOMB, 6, 5);
        market.sell(1, "minecraft:bread", 4, 8);
        market.sell(1, "minecraft:lantern", 2, 6);
        market.sell(2, "minecraft:lead", 2, 4);
        market.sell(3, "minecraft:spyglass", 1, 2);
    }

    /** 由附加模组的居民清单登记 */
    public static void register() {
        FAMILY.villager(Miller::new);
    }
}
