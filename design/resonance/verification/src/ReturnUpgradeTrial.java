package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** 从 1.10 的谷内测试副本开始，确认旧村能提供回程，主世界旧紫水晶底座不会冒充门芯 */
final class ReturnUpgradeTrial implements TrialPlan {
    private static final BlockPos ALTAR = AltarFixture.RETURN;
    private final FieldVisit visit;
    private final ServerLevel home;

    /** 只接受旧版在谷内退出的测试存档 */
    ReturnUpgradeTrial(MinecraftServer server, boolean reviewing) {
        if (!reviewing) {
            throw new IllegalArgumentException("旧村回程测试需要修复前的副本");
        }
        visit = new FieldVisit(server, false);
        home = server.overworld();
    }

    /** 玩家不必先返回主世界触发一次来程，桥头应主动检查旧祭坛 */
    @Override
    public boolean advance(int tick) {
        if (tick == 60) {
            ServerLevel valley = visit.level;
            var flags = valley.getServer().getCommandStorage().get(Identifier.parse("sapphirelogic:echo_vale"));
            System.out.println("OLD RETURN checked=" + flags.getBooleanOr("sanctum_checked", false)
                    + " base=" + valley.getBlockState(ALTAR) + " old=" + valley.getBlockState(ALTAR.above(2)));
            if (!AltarPattern.problem(valley, ALTAR).isEmpty()) {
                reportBlocks(valley);
                throw new IllegalStateException("完整的旧回程台没有升级");
            }
            visit.command("gamemode survival");
            visit.command("tp @s -19.5 67.1 11.5 90 12");
        }
        if (tick > 60 && visit.player.level() == home) {
            BlockPos spawn = home.getRespawnData().pos();
            visit.expect(spawn.closerToCenterThan(visit.player.position(), 14), "旧主世界缺少门芯时没有返回出生点");
            System.out.println("OLD RETURN worldSpawn=" + spawn + " player=" + visit.player.position());
            return visit.report();
        }
        if (tick > 500) {
            throw new IllegalStateException("旧村回程超时");
        }
        return false;
    }

    /** 补建被阻止时记录现场，区分玩家改建与旧图纸不匹配 */
    private void reportBlocks(ServerLevel level) {
        BlockPos corner = ALTAR.offset(-3, 0, -3);
        for (BlockPos pos : BlockPos.betweenClosed(corner, ALTAR.offset(3, 7, 3))) {
            if (!level.isEmptyBlock(pos)) {
                System.out.println("OLD BLOCK " + pos.subtract(ALTAR) + " " + level.getBlockState(pos));
            }
        }
    }

    /** 本项检查存档内容和玩家坐标 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }
}
