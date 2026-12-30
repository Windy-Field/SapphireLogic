package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 在独立拍摄世界检查五种职业的实物、货币与交易界面 */
final class TradeVisit implements TrialPlan {
    private static final String[] JOBS = {"miller", "clockmaker", "field_farmer", "river_fisher", "indigo_weaver"};
    private static final int[] COUNTS = {6, 7, 6, 6, 6};
    private static final int START = 320;
    private static final int DURATION = 104;
    private final FieldVisit trip;
    private int readyAt;
    private volatile int progress;
    private final Villager[] villagers = new Villager[JOBS.length];

    /** 使用谷地测试场的命令和注册名查询 */
    TradeVisit(MinecraftServer server) {
        trip = new FieldVisit(server, false);
    }

    /** 合影、近照和各自交易界面的截图时刻 */
    @Override
    public int photo(int frame, int previous) {
        int now = progress;
        int[] early = {139, 205, 242, 300};
        for (int shot : early) {
            if (previous < shot && now >= shot && now < shot + 8) {
                return shot;
            }
        }
        if (now >= START) {
            int offset = (now - START) % DURATION;
            int start = now - offset;
            int[] moments = {14, 42, 82};
            for (int shot : moments) {
                if (start + shot > previous && offset >= shot && offset < shot + 6) {
                    return start + shot;
                }
            }
        }
        return 0;
    }

    /** 先核对真正入住的村民，再把他们排到田埂前方便比较外观 */
    @Override
    public boolean advance(int elapsed) {
        if (elapsed == 16) {
            trip.command("function sapphirelogic:resonance/land");
        }
        if (readyAt == 0) {
            var storage = trip.level.getServer().getCommandStorage();
            if (storage.get(Identifier.parse("sapphirelogic:echo_vale")).getBooleanOr("ready", false)) {
                readyAt = elapsed;
                System.out.println("VALLEY READY " + readyAt);
            } else if (elapsed > 360) {
                throw new IllegalStateException("回声谷没有完成初次放置 " + trip.player.position());
            }
            return false;
        }
        int tick = elapsed - readyAt;
        progress = tick;
        if (tick == 90) {
            trip.command("time of sapphirelogic:resonance set 3200");
            trip.command("gamemode spectator");
            trip.command("tp @s 29.5 77 52 180 26");
        }
        if (tick == 145) {
            trip.census();
            gather();
        }
        if (tick == 199 || tick == 236) {
            trip.command("tp @s 30.5 68.45 40.5 180 9");
        }
        if (tick == 288) {
            trip.command("tp @s 29 68.2 39.3 -165 10");
        }
        if (tick < START) {
            return false;
        }
        int index = (tick - START) / DURATION;
        if (index >= JOBS.length) {
            return poses(tick - START - JOBS.length * DURATION);
        }
        inspect(index, (tick - START) % DURATION);
        return false;
    }

    /** 在拍摄副本检查行走与卧姿，真实寻床和工作行为由昼夜试验另行验证 */
    private boolean poses(int tick) {
        Villager farmer = villagers[2];
        if (tick == 0) {
            trip.command("tp @s 34 68 37 132 14");
            farmer.setNoAi(false);
            farmer.getNavigation().moveTo(30.5, 68, 40.5, 0.46);
        }
        if (tick == 56) {
            trip.command("time of sapphirelogic:resonance set 15900");
            farmer.setNoAi(true);
            farmer.snapTo(29.5, 68, 25.5);
            trip.expect(farmer.startSleeping(new BlockPos(28, 68, 24)), "sleep posture");
            trip.command("tp @s 29.3 68.3 27.5 164 25");
        }
        if (tick == 108) {
            trip.command("tp @s 30.5 68 25.5 110 23");
        }
        if (tick == 140) {
            trip.command("tp @s 28.5 68 27.7 180 19");
        }
        if (tick == 160) {
            trip.expect(farmer.isSleeping(), "lost sleep pose");
            return trip.report();
        }
        return false;
    }

    /** 集合的是实际村民，保留各自职业和原先的库存 */
    private void gather() {
        AABB market = new AABB(-52, 52, -43, 64, 96, 60);
        for (int index = 0; index < JOBS.length; index = index + 1) {
            Villager resident = (Villager) trip.find(JOBS[index], market);
            villagers[index] = resident;
            resident.setNoAi(true);
            resident.snapTo(30.5 + (index - 2) * 1.7, 68, 34.35);
            resident.setXRot(0);
            resident.setYRot(0);
            resident.setYHeadRot(0);
            resident.yBodyRot = 0;
        }
    }

    /** 空手打开同一位村民的交易，真实取走本店的第一样商品 */
    private void inspect(int index, int time) {
        Villager resident = villagers[index];
        double x = resident.getX();
        if (time == 0) {
            trip.command("tp @s " + x + " 68 37.6 180 9");
        }
        if (time == 31) {
            trip.command("tp @s " + (x - 1.2) + " 68 37.25 -158 9");
        }
        if (time == 48) {
            trip.command("tp @s " + x + " 68 36.25 180 9");
            trip.command("gamemode survival");
        }
        if (time == 55) {
            trip.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            trip.player.interactOn(resident, InteractionHand.MAIN_HAND, Vec3.ZERO);
        }
        if (time == 86) {
            transact(index);
            trip.player.closeContainer();
            trip.command("gamemode spectator");
        }
    }

    /** 所有交易都应有且只有一端为蓝宝石，不接受蓝晶粉 */
    private void transact(int index) {
        MerchantMenu menu = (MerchantMenu) trip.player.containerMenu;
        String name = JOBS[index];
        Item gem = BuiltInRegistries.ITEM.getValue(Identifier.parse("sapphirelogic:sapphire"));
        Item dust = BuiltInRegistries.ITEM.getValue(Identifier.parse("sapphirelogic:sapphire_dust"));
        trip.expect(menu.getOffers().size() == COUNTS[index], name + " offer count");
        for (var offer : menu.getOffers()) {
            boolean purchase = offer.getBaseCostA().is(gem);
            trip.expect(purchase != offer.getResult().is(gem), name + " currency");
            trip.expect(!offer.satisfiedBy(new ItemStack(dust, 64), ItemStack.EMPTY), name + " dust");
        }
        for (int offerIndex = 0; offerIndex < menu.getOffers().size(); offerIndex = offerIndex + 1) {
            var offer = menu.getOffers().get(offerIndex);
            int before = offer.getUses();
            menu.setSelectionHint(offerIndex);
            menu.getSlot(0).set(offer.getCostA().copy());
            menu.updateSellItem();
            ItemStack result = menu.quickMoveStack(trip.player, 2);
            trip.expect(offer.getUses() == before + 1 && !result.isEmpty(), name + " checkout");
            trip.expect(menu.getSlot(0).getItem().isEmpty(), name + " cost");
            System.out.println("VALLEY MARKET " + name + " " + offer.getBaseCostA() + " -> " + result);
        }
    }
}
