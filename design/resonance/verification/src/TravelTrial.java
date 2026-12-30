package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.tools.signal.CrystalClock;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 主世界按生存模式实测取消、拆角和完整蓄能，重进谷内的存档后再走回程祭坛 */
final class TravelTrial implements TrialPlan {
    private static final BlockPos GATE = new BlockPos(48, 181, 32);
    private static final BlockPos CLOCK = GATE.north().above();
    private static final BlockPos TORCH = CLOCK.east();
    private static final BlockPos BANK = AltarFixture.RETURN;
    private final MinecraftServer server;
    private final ServerPlayer player;
    private final boolean returning;
    private int arrived;
    private int started;

    /** 主世界祭坛远离出生点，以便区分个人回程与默认落点 */
    TravelTrial(MinecraftServer server, boolean returning) {
        this.server = server;
        this.player = server.getPlayerList().getPlayers().getFirst();
        this.returning = returning;
    }

    /** 两次启动使用同一个世界的副本 */
    @Override
    public boolean advance(int tick) {
        if (returning) {
            returnTrip(tick);
        } else {
            outbound(tick);
        }
        require(tick < 550, "共鸣或跨维度等待超时");
        if (arrived > 0 && tick >= arrived + 105) {
            require(player.level().dimension() == destination(), "刚抵达就意外传回");
            System.out.println("TRIP SAVED returning=" + returning + " " + player.position());
            System.out.println("VALLEY FINISHED failures=0");
            return true;
        }
        return false;
    }

    /** 中途走下祭坛和拆掉火把都应取消，不应留下运行中的时钟 */
    private void outbound(int tick) {
        ServerLevel home = server.overworld();
        if (tick == 20) {
            prepareGround(home);
            command("tp @s 48.5 181 35.5 180 12");
            player.resetFallDistance();
            command("gamemode survival");
        }
        if (tick == 40 || tick == 80 || tick == 130) {
            command("tp @s 48.5 182 32.5 180 28");
            started = tick;
        }
        if (tick == 59) {
            require(running(home), "站在中心没有启动振荡器");
            command("tp @s 48.5 181 35.5 180 12");
        }
        if (tick == 70) {
            require(!running(home), "离开后振荡器仍在运行");
        }
        if (tick == 98) {
            require(running(home), "重新踏入时未开始蓄能");
            home.setBlockAndUpdate(TORCH, Blocks.AIR.defaultBlockState());
        }
        if (tick == 109) {
            require(!running(home), "拆掉火把仍可蓄能");
            home.setBlockAndUpdate(TORCH, AltarFixture.state("sapphirelogic:sapphire_torch"));
            command("tp @s 48.5 181 35.5 180 12");
            System.out.println("TRIP CANCEL exit=ok torch=ok");
        }
        if (arrived == 0 && player.level().dimension() == Passage.VALLEY) {
            require(started == 130 && tick - started >= 80, "默认档没有完成四个周期");
            require(BANK.closerToCenterThan(player.position(), 9), "落点偏离桥头");
            require(!running(home), "离开主世界后未停止临时振荡器");
            require(AltarPattern.problem(player.level(), BANK).isEmpty(), "桥头回程祭坛不完整");
            arrived = tick;
            command("tp @s -15.5 68 11.5 90 9");
            System.out.println("TRIP OUT elapsed=" + (tick - started));
        }
    }

    /** 等原版完成玩家和区块恢复，再站到村庄内的祭坛上 */
    private void returnTrip(int tick) {
        if (tick == 25) {
            require(player.level().dimension() == Passage.VALLEY, "重开后维度不符");
            require(AltarPattern.problem(player.level(), BANK).isEmpty(), "重开后回程祭坛不完整");
            command("gamemode survival");
        }
        if (tick == 55) {
            command("tp @s -19.5 67 11.5 90 20");
            started = tick;
        }
        if (tick > 55 && arrived == 0 && player.level().dimension() == Level.OVERWORLD) {
            require(tick - started >= 80, "回程过早");
            require(GATE.closerToCenterThan(player.position(), 6), "未返回个人入口");
            require(!GATE.above().equals(player.blockPosition()), "回程落在祭坛触发格");
            require(AltarPattern.isCore(player.level(), GATE), "返回后祭坛缺失");
            arrived = tick;
            System.out.println("TRIP BACK elapsed=" + (tick - started));
        }
    }

    /** 先检查旧的双层结构不会触发传送，再搭完整祭坛 */
    private void prepareGround(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(GATE.offset(-6, -1, -6), GATE.offset(6, -1, 6))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(GATE, Blocks.AMETHYST_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(GATE.above(), AltarFixture.state("sapphirelogic:amethyst_oscillator"));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(GATE), Direction.UP, GATE, false);
        var response = UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, hit);
        require(!response.consumesAction(), "旧双层结构不应传送");
        level.setBlockAndUpdate(GATE.above(), Blocks.AIR.defaultBlockState());
        AltarFixture.build(level, GATE, Direction.NORTH);
        require(AltarPattern.problem(level, GATE).isEmpty(), "最小祭坛未识别");
    }

    /** 只读取时钟实际运行状态，不通过测试代码修改它 */
    private boolean running(ServerLevel level) {
        BlockState state = level.getBlockState(CLOCK);
        CrystalClock clock = (CrystalClock) state.getBlock();
        return clock.isRunning(state);
    }

    /** 按此次测试方向确定目的地 */
    private net.minecraft.resources.ResourceKey<Level> destination() {
        if (returning) {
            return Level.OVERWORLD;
        }
        return Passage.VALLEY;
    }

    /** 保留第一次抵达后的实机画面 */
    @Override
    public int photo(int tick, int previous) {
        if (arrived > 0 && previous == 0 && tick > arrived + 35) {
            return tick;
        }
        return 0;
    }

    /** 只操作当前测试世界的玩家 */
    private void command(String text) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "execute as @a at @s run " + text);
    }

    /** 任何一次检查失败都应在日志中给出具体原因 */
    private void require(boolean valid, String reason) {
        if (!valid) {
            throw new IllegalStateException(reason);
        }
    }
}
