package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import dev.sapphirelogic.tools.signal.CrystalClock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

/** 两人从不同祭坛同时出发，第三人中途断线。三人从同一回程祭坛返回各自入口 */
final class PartyTravelTrial implements TrialPlan {
    private static final BlockPos WEST = new BlockPos(34, 181, 32);
    private static final BlockPos EAST = WEST.east(22);
    private static final int START = 130;
    private static final int REJOIN = START + 45;
    private static final int LIMIT = 1100;
    private static final double GAP = 0.33;
    private final FieldVisit visit;
    private final ServerLevel home;
    private TrialPlayer west;
    private TrialPlayer east;
    private TrialPlayer late;
    private UUID account;
    private int arrived;
    private int returning;
    private int finished;

    /** 由本机观察者保留主世界两个入口附近的区块 */
    PartyTravelTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        home = server.overworld();
    }

    /** 玩家进入了哪一维度由服务器判断 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 通过正常充能和区块票进出，不向玩家直接写入回程坐标 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("tp @s 45.5 188 35.5 180 35");
            visit.command("difficulty peaceful");
        }
        if (tick == 95) {
            build(WEST);
            build(EAST);
        }
        if (tick == START) {
            west = new TrialPlayer(home, "GateAda", GameType.SURVIVAL, WEST.above());
            east = new TrialPlayer(home, "GateBo", GameType.SURVIVAL, EAST.above());
            late = new TrialPlayer(home, "GateChen", GameType.SURVIVAL, WEST.above());
            west.stand(WEST.above(), -GAP);
            late.stand(WEST.above(), GAP);
        }
        if (tick < START) {
            return false;
        }
        west.receive();
        east.receive();
        late.receive();
        if (tick == START + 34) {
            account = late.actor.getUUID();
            late.close();
        }
        if (tick == REJOIN) {
            visit.expect(running(WEST), "一人断线中断了同伴的充能");
            late = new TrialPlayer(home, "GateChen", account, GameType.SURVIVAL, WEST.above());
            late.stand(WEST.above(), GAP);
        }
        if (returning == 0) {
            outbound(tick);
        } else {
            homeward(tick);
        }
        if (tick > LIMIT || finished > 0 && tick >= finished + 20) {
            visit.expect(finished > 0, "三人未能全部完成往返");
            west.close();
            east.close();
            late.close();
            return visit.report();
        }
        return false;
    }

    /** 两处最小祭坛的材料相同，唯一差别是坐标 */
    private void build(BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5))) {
            home.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        AltarFixture.build(home, center, Direction.NORTH);
        visit.expect(AltarPattern.problem(home, center).isEmpty(), "祭坛搭建失败 " + center);
    }

    /** 读取原来没有通电的时钟，确认最后一人离开后机芯才停 */
    private boolean running(BlockPos center) {
        var state = home.getBlockState(center.north().above());
        CrystalClock clock = (CrystalClock) state.getBlock();
        return clock.isRunning(state);
    }

    /** 抵达位置必须能同时站下三位玩家，晚来的连接不能接走上一条连接的进度 */
    private void outbound(int tick) {
        if (late.actor.level() == visit.level) {
            visit.expect(tick - REJOIN >= 60, "重连继承了旧充能");
        }
        if (west.actor.level() == visit.level && east.actor.level() == visit.level && arrived == 0) {
            arrived = tick;
            visit.expect(!west.actor.blockPosition().equals(east.actor.blockPosition()), "同时抵达落到同一格");
            visit.expect(AltarPattern.problem(visit.level, AltarFixture.RETURN).isEmpty(), "多人建村没有建好回程祭坛");
            visit.expect(!running(EAST), "空祭坛没有停止");
            System.out.println("PARTY gates arrived=" + tick + " west=" + west.actor.position() + " east=" + east.actor.position());
        }
        if (arrived != 0 && late.actor.level() == visit.level && tick > arrived + 20) {
            visit.expect(!running(WEST), "最后一人离开后原祭坛仍在运行");
            visit.expect(!late.actor.blockPosition().equals(west.actor.blockPosition()), "迟到的玩家压住第一人");
            visit.expect(!late.actor.blockPosition().equals(east.actor.blockPosition()), "迟到的玩家压住第二人");
            returning = tick;
            west.stand(AltarFixture.RETURN.above(), -GAP);
            east.stand(AltarFixture.RETURN.above(), GAP);
        }
    }

    /** 同一回程门芯读取每个人自己的入口，后返回的人不能占用先回者的落点 */
    private void homeward(int tick) {
        if (tick == returning + 115) {
            late.stand(AltarFixture.RETURN.above());
        }
        if (finished == 0 && west.actor.level() == home && east.actor.level() == home && late.actor.level() == home) {
            visit.expect(WEST.closerToCenterThan(west.actor.position(), 6), "西门玩家回错入口");
            visit.expect(EAST.closerToCenterThan(east.actor.position(), 6), "东门玩家回错入口");
            visit.expect(WEST.closerToCenterThan(late.actor.position(), 6), "重连者回错入口");
            visit.expect(!late.actor.blockPosition().equals(west.actor.blockPosition()), "回程落点和队友重叠");
            finished = tick;
            System.out.println("PARTY gates returned=" + tick + " west=" + west.actor.position()
                    + " east=" + east.actor.position() + " last=" + late.actor.position());
        }
    }
}
