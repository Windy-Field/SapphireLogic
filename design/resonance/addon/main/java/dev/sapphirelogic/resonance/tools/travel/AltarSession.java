package dev.sapphirelogic.resonance.tools.travel;

import dev.sapphirelogic.tools.signal.CrystalClock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** 同一祭坛只启动一台时钟和一组粒子，每名玩家分别累计四个周期 */
public final class AltarSession {
    private static final int REQUIRED_BEATS = 4;
    private static final int MIN_STEP_TICKS = 5;
    private final ServerLevel level;
    private final BlockPos center;
    private final BlockPos clockPos;
    private final CrystalClock clock;
    private final boolean automatic;
    private final Map<UUID, Charge> visitors = new HashMap<>();
    private boolean high;
    private long lastChime = Long.MIN_VALUE;
    private int displayed = AltarLight.STOP;

    /** 借用正在运行的时钟，原先停机的时钟由祭坛临时启动 */
    public AltarSession(ServerLevel level, BlockPos center, BlockPos clockPos) {
        this.level = level;
        this.center = center;
        this.clockPos = clockPos;
        BlockState state = level.getBlockState(clockPos);
        clock = (CrystalClock) state.getBlock();
        automatic = !clock.isRunning(state);
        high = state.getValue(BlockStateProperties.POWERED);
        if (automatic) {
            clock.setRunning(level, clockPos, state, true);
        }
    }

    /** 后来的玩家从自己的第一拍开始，不能跳过前面几拍 */
    public void enter(ServerPlayer player) {
        visitors.put(player.getUUID(), new Charge());
        AltarEffects.progress(player, 0, REQUIRED_BEATS);
    }

    /** 创造模式改用回程命令时，退出自己的蓄能，不打断同伴 */
    public void leave(ServerPlayer player) {
        visitors.remove(player.getUUID());
    }

    /** 仅在有参与者时检查结构并读取真实上升沿，返回是否还需要继续更新 */
    public boolean tick(MinecraftServer server) {
        boolean intact = intact();
        boolean pulse = false;
        if (intact) {
            boolean powered = level.getBlockState(clockPos).getValue(BlockStateProperties.POWERED);
            pulse = powered && !high;
            high = powered;
        }
        int strongest = 0;
        Iterator<Map.Entry<UUID, Charge>> iterator = visitors.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Charge> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                iterator.remove();
            } else if (!intact || player.level() != level || !AltarPattern.standing(player, center)) {
                AltarEffects.tell(player, "cancelled");
                iterator.remove();
            } else if (entry.getValue().finished(server, player, pulse)) {
                iterator.remove();
            } else {
                strongest = Math.max(strongest, entry.getValue().beats);
            }
        }
        if (visitors.isEmpty()) {
            close();
            return false;
        }
        // 同一祭坛共享亮度，后来走近的旁观者最长只需等半秒
        if (strongest != displayed || level.getGameTime() % AltarLight.REFRESH == 0) {
            AltarLight.send(level, center, strongest);
            displayed = strongest;
        }
        AltarEffects.gather(level, center);
        return true;
    }

    /** 仅关闭本次临时开启的振荡器，不动玩家的档位或原本运行的电路 */
    public void close() {
        AltarLight.send(level, center, AltarLight.STOP);
        if (!automatic || !level.isLoaded(clockPos)) {
            return;
        }
        BlockState state = level.getBlockState(clockPos);
        if (state.is(clock)) {
            clock.setRunning(level, clockPos, state, false);
        }
    }

    /** 拆掉火把、关停时钟或换掉任意一块底座都会中断本次行程 */
    private boolean intact() {
        if (!level.isLoaded(center) || !level.isLoaded(clockPos)) {
            return false;
        }
        BlockState state = level.getBlockState(clockPos);
        return state.is(clock) && clock.isRunning(state) && AltarPattern.problem(level, center).isEmpty();
    }

    /** 每人单独等待目的地区块，慢速加载不阻塞同一座祭坛上的其他玩家 */
    private final class Charge {
        private int beats;
        private int ticksSinceBeat;
        private Passage trip;

        /** 四个完整的时钟周期后再请求目的地区块，极快的振荡器也留出离开的时间 */
        private boolean finished(MinecraftServer server, ServerPlayer player, boolean pulse) {
            if (trip != null) {
                return trip.finished(server, player);
            }
            ticksSinceBeat = ticksSinceBeat + 1;
            if (ticksSinceBeat % 20 == 0) {
                AltarEffects.progress(player, beats, REQUIRED_BEATS);
            }
            if (!pulse || ticksSinceBeat < MIN_STEP_TICKS) {
                return false;
            }
            ticksSinceBeat = 0;
            beats = beats + 1;
            // 多人同拍时只播放一声，进度依然按人分别显示
            if (lastChime != level.getGameTime()) {
                AltarEffects.beat(level, center, beats);
                lastChime = level.getGameTime();
            }
            AltarEffects.progress(player, beats, REQUIRED_BEATS);
            if (beats < REQUIRED_BEATS) {
                return false;
            }
            ServerLevel target = server.overworld();
            if (level == server.overworld()) {
                target = server.getLevel(Passage.VALLEY);
            }
            if (target == null) {
                AltarEffects.tell(player, "missing");
                return true;
            }
            trip = new Passage(player, target, center);
            AltarEffects.tell(player, "loading");
            return false;
        }
    }
}
