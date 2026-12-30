package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import dev.sapphirelogic.tools.signal.CrystalClock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 只在新建的测试副本里检查村庄祭坛、旧村补建保护和玩家时钟 */
final class AltarTour implements TrialPlan {
    private static final BlockPos CENTER = AltarFixture.RETURN;
    private static final BlockPos CLOCK = CENTER.west().above();
    private static final int[] PHOTOS = {85, 145, 212};
    private final MinecraftServer server;
    private final FieldVisit visit;
    private final ServerLevel level;
    private int arrival;
    private volatile int elapsed;

    /** 使用回声谷的真实模板，不预先放置任何祭坛方块 */
    AltarTour(MinecraftServer server) {
        this.server = server;
        visit = new FieldVisit(server, false);
        level = visit.level;
    }

    /** 等地形和完整村庄生成后再检查 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("function sapphirelogic:resonance/land");
        }
        if (arrival == 0) {
            var state = server.getCommandStorage().get(Identifier.parse("sapphirelogic:echo_vale"));
            if (state.getBooleanOr("ready", false) && visit.player.level() == level) {
                arrival = tick;
            } else if (tick > 440) {
                throw new IllegalStateException("回声谷未完成生成");
            }
            return false;
        }
        elapsed = tick - arrival;
        if (elapsed == 16) {
            visit.expect(AltarPattern.problem(level, CENTER).isEmpty(), "村庄祭坛不完整");
            visit.expect(level.isEmptyBlock(CENTER.east(3).above(2)), "祭坛台阶入口有遮挡");
            visit.command("gamemode spectator");
            visit.command("weather clear");
            visit.command("time set 1500");
            visit.command("tp @s -11.5 75.4 14.5 110.5 42");
        }
        if (elapsed == 100) {
            visit.command("tp @s -19.5 70.4 11.5 90 90");
        }
        if (elapsed == 158) {
            visit.command("time set 11900");
            visit.command("tp @s -9.5 73.2 11.5 90 30");
        }
        if (elapsed == 230) {
            checkUpgrade();
        }
        if (elapsed == 255) {
            switchClock(true);
            visit.command("tp @s -19.5 67 11.5 90 10");
            visit.command("gamemode survival");
        }
        if (elapsed == 283) {
            visit.command("tp @s -15.5 68 11.5 90 10");
        }
        if (elapsed == 300) {
            BlockState state = level.getBlockState(CLOCK);
            CrystalClock block = (CrystalClock) state.getBlock();
            visit.expect(block.isRunning(state), "离开时误关了玩家启动的振荡器");
            switchClock(false);
            System.out.println("ALTAR TOUR playerClock=checked");
            return visit.report();
        }
        return false;
    }

    /** 模拟升级前已建村的两种情况，遇到玩家箱子就必须完全放弃补建 */
    private void checkUpgrade() {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-3, 0, -3), CENTER.offset(3, 7, 3))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        BlockPos chest = CENTER.south().east();
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        upgrade();
        visit.expect(level.getBlockState(chest).is(Blocks.CHEST), "补建覆盖玩家的箱子");
        visit.expect(level.isEmptyBlock(CENTER), "遇到障碍后留下残缺祭坛");
        level.setBlockAndUpdate(chest, Blocks.AIR.defaultBlockState());
        upgrade();
        visit.expect(AltarPattern.problem(level, CENTER).isEmpty(), "空地未能补建祭坛");
        System.out.println("ALTAR TOUR protected=checked migration=checked");
    }

    /** 仅在隔离测试存档清除一次性记录，使用实际发布数据包中的补建函数 */
    private void upgrade() {
        visit.command("data remove storage sapphirelogic:echo_vale sanctum_checked");
        visit.command("function sapphirelogic:resonance/echo_vale/altar");
    }

    /** 模拟玩家事先开启振荡器 */
    private void switchClock(boolean running) {
        BlockState state = level.getBlockState(CLOCK);
        CrystalClock clock = (CrystalClock) state.getBlock();
        clock.setRunning(level, CLOCK, state, running);
    }

    /** 在白天、俯视和傍晚三个视角各留一张实机图 */
    @Override
    public int photo(int tick, int previous) {
        for (int shot : PHOTOS) {
            if (elapsed >= shot && elapsed < shot + 12 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }
}
