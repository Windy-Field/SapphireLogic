package dev.sapphirelogic.resonance.check;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** 把整村、独立建筑、空中站、演算庭和水工坊的通行路线放进同一次测试 */
final class StairTrial implements TrialPlan {
    private static final String[] SITES = {
            "echo_village", "loom_house", "bell_tower", "tide_weir",
            "waterworks", "tide_station", "tide_court",
            "archive", "observatory", "relay", "needle", "outcrop",
            "willow", "west_bridge", "south_bridge", "east_bridge", "tide_gate"
    };
    private final FieldVisit visit;
    private final ServerLevel level;
    private final StairWalker walker;

    /** 使用临时世界内的玩家，不修改真实存档 */
    StairTrial(MinecraftServer server) {
        level = server.overworld();
        visit = new FieldVisit(server, false);
        walker = new StairWalker(visit.player);
    }

    /** 一次只读一个模板，避免同一刻加载所有建筑 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            visit.command("gamemode survival");
            visit.command("tp @s 8.5 191 8.5");
        }
        int index = tick - 25;
        if (index < 0) {
            return false;
        }
        if (index == SITES.length) {
            walker.finish();
            return visit.report();
        }
        Identifier id = Identifier.fromNamespaceAndPath("sapphirelogic", SITES[index]);
        StairModel site = new StairModel(level, id);
        site.test(walker);
        return false;
    }

    /** 逐步位移记录在日志中，不需要截取测试场地 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }
}
