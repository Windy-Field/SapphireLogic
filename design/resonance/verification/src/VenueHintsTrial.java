package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.resonance.tools.hud.ArenaHints;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** 三座自然建筑共用一次客户端实测，检查开战前的文字与实际激活后的空白 */
final class VenueHintsTrial implements TrialPlan {
    private static final int[] FRAMES = {125, 171, 216, 273, 488, 553, 747, 822, 871};
    private static final String[] EXPECTED = {
            "last_station", "creative", "peaceful", "", "clock_court", "", "induction_forge", "", ""
    };
    private final FieldVisit visit;
    private volatile int tested;
    private volatile String error;
    private Venue station;
    private Venue court;
    private Forge forge;

    /** 除了三种开战方式，也检查和平和创造模式的差别 */
    VenueHintsTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 对照当前语言检查，任何一次遗漏都让测试失败 */
    @Override
    public int photo(int tick, int previous) {
        if (tested >= FRAMES.length || tick < FRAMES[tested]) {
            return 0;
        }
        var game = Minecraft.getInstance();
        Component hint = ArenaHints.current(game.player);
        String key = EXPECTED[tested];
        String text = "";
        if (hint != null) {
            text = hint.getString();
        }
        String expected = "";
        if (!key.isEmpty()) {
            String id = "arena.sapphirelogic_resonance." + key;
            expected = Component.translatable(id).getString();
            if (expected.equals(id)) {
                error = "没有翻译 " + id;
            }
        }
        if (!text.equals(expected)) {
            error = "场地提示不符 tick=" + tick + " 实际=" + text + " 预期=" + expected;
        }
        System.out.println("VENUE HINT tick=" + tick + " key=" + key + " actual=" + text
                + " occupied=" + ArenaHints.occupied(game));
        int frame = FRAMES[tested];
        tested = tested + 1;
        return frame;
    }

    /** 试验员亲自走入、交互或按下蓝钮，不能直接修改守卫的休眠状态 */
    @Override
    public boolean advance(int tick) {
        if (tick == 16) {
            visit.command("difficulty normal");
            visit.command("time of sapphirelogic:resonance set 3150");
            var search = new SiteSearch(visit.level, "last_station");
            station = new Venue(visit, search, search.find(0, 0), 3);
            station.view(0, 0, 20, 0, 4, 0);
        }
        if (tick == 65) {
            visit.command("gamemode survival");
        }
        if (tick == 140) {
            visit.command("gamemode creative");
        }
        if (tick == 184) {
            visit.command("difficulty peaceful");
        }
        if (tick == 228) {
            visit.command("difficulty normal");
            visit.command("gamemode survival");
            station.view(0, 0, 8, 0, 4, 0);
        }
        if (tick == 280) {
            station.inspect(tick);
            var machine = visit.level.getEntitiesOfClass(Listener.class, station.room()).getFirst();
            visit.expect(machine.phase() != Phase.SLEEP, "靠近报务员没有开战");
            visit.command("gamemode creative");
            var search = new SiteSearch(visit.level, "clock_court");
            // 跨区传送后需要等实体和钟楼上方的高区段同时加载
            court = new Venue(visit, search, search.find(0, 0), 1);
            court.view(0, 2, 18, 0, 6, 0);
        }
        if (tick == 508) {
            court.view(0, 2, 5, 0, 6, 0);
        }
        if (tick == 520) {
            court.inspect(tick);
            var guardian = visit.level.getEntitiesOfClass(PendulumColossus.class, court.room()).getFirst();
            visit.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
            visit.player.interactOn(guardian, InteractionHand.MAIN_HAND, Vec3.ZERO);
            visit.expect(guardian.phase() != Phase.SLEEP, "紫水晶没有唤醒巨像");
        }
        if (tick == 571) {
            visit.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            var search = new SiteSearch(visit.level, "induction_forge");
            forge = new Forge(visit, search, search.forge(false));
            forge.view(0, 2, 23, 0, 3, 0);
        }
        if (forge != null) {
            forge.inspect(tick);
        }
        if (tick == 844) {
            visit.command("gamemode spectator");
            forge.view(0, 6, 42, 0, 9, 0);
        }
        if (tick == 890) {
            visit.expect(tested == FRAMES.length, "漏检场地提示 " + tested);
            if (error != null) {
                visit.expect(false, error);
            }
            return visit.report();
        }
        return false;
    }

    /** 钟庭和末班站只需要确认入口坐标，机柜操作由锻场专门处理 */
    private static final class Venue extends Expedition {
        /** 使用模板的实际方向和各自的地基高度 */
        Venue(FieldVisit visit, SiteSearch search, ChunkPos position, int depth) {
            super(visit, search, position, depth);
        }

        /** 两种近身开战的守卫都应当只有一位 */
        @Override
        void inspect(int tick) {
            visit.expect(visit.level.getEntitiesOfClass(ArenaGuardian.class, room()).size() == 1, "守卫数量不符 " + tick);
        }
    }

    /** 复用锻场的正常断点和蓝色开关，避免测试绕过线路 */
    private static final class Forge extends ForgeFloor {
        /** 在一座自然生成的锻场执行 */
        Forge(FieldVisit visit, SiteSearch search, ChunkPos position) {
            super(visit, search, position);
        }

        /** 先填线再启动，给电路留下传播的时间 */
        @Override
        void inspect(int tick) {
            if (tick == 760) {
                view(0, 2, -16, 0, 2, -19);
                place(gap(0), "sapphire_dust");
            }
            if (tick == 777) {
                panel(0, true);
            }
            if (tick == 825) {
                var knight = visit.level.getEntitiesOfClass(ArenaGuardian.class, room()).getFirst();
                visit.expect(knight.phase() != Phase.SLEEP, "柜子启用后骑士仍在休眠");
            }
        }
    }
}
