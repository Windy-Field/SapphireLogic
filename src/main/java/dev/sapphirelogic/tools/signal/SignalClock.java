package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.memory.RegisterClock;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 每个维度有独立的待采样清单。游戏决定哪些预约已到期，所有到期元件在同一阶段提交 */
public final class SignalClock {
    private static final int DELAY = 1;
    private static final Map<ServerLevel, SignalClock> CLOCKS = new WeakHashMap<>();

    private final RegisterClock registers = new RegisterClock();
    private final FeedbackPairs feedback = new FeedbackPairs();
    private final Set<BlockPos> requested = new LinkedHashSet<>();
    private final Map<BlockPos, Reading> sampled = new HashMap<>();
    private final Map<BlockPos, Reading> changes = new LinkedHashMap<>();
    private long sampledAt = Long.MIN_VALUE;
    private boolean publishing;

    /** 让同一排的存储单元共用本维度的采样与写回阶段 */
    public static RegisterClock registers(ServerLevel level) {
        return clock(level).registers;
    }

    /** 邻居通知可能来自输入端或输出端。同一位置一刻内只需读取一次最终输入 */
    public static void request(Level world, BlockPos pos, Block device) {
        if (!(world instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel) world;
        SignalClock clock = clock(level);
        clock.requested.add(pos.immutable());
        level.scheduleTick(pos, device, DELAY);
        BlockPos partner = clock.feedback.resume(pos);
        if (partner != null && SapphireSignal.loaded(level, partner) && level.getBlockState(partner).is(device)) {
            clock.requested.add(partner);
            level.scheduleTick(partner, device, DELAY);
        }
    }

    /** 在原版处理本刻的按钮释放、火把和逻辑门之前，保存上一刻稳定下来的输入 */
    public static void begin(ServerLevel level) {
        SignalClock clock = CLOCKS.get(level);
        if (clock == null) {
            return;
        }
        long time = level.getGameTime();
        if (time != clock.sampledAt) {
            clock.sampled.clear();
            clock.sampledAt = time;
        }
        clock.registers.sample(level);
        if (clock.requested.isEmpty()) {
            return;
        }
        Set<BlockPos> batch = new LinkedHashSet<>(clock.requested);
        clock.requested.clear();
        for (BlockPos pos : batch) {
            if (SapphireSignal.loaded(level, pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof TimedDevice) {
                    TimedDevice device = (TimedDevice) state.getBlock();
                    clock.sampled.put(pos, new Reading(level, pos, state, device));
                }
            }
        }
    }

    /** 仅原版预约刻实际触发的元件可以写回。旧存档的预约没有内存快照，仍在写回前读取 */
    public static void due(ServerLevel level, BlockPos pos, BlockState state, TimedDevice device) {
        SignalClock clock = clock(level);
        Reading reading = clock.sampled.remove(pos);
        if (reading == null || reading.previous != state) {
            reading = new Reading(level, pos, state, device);
        }
        // 同一刻内可能收到多次邻居通知，延时器只能在实际到期时记下一次输入
        reading.next = device.advance(level, pos, state, reading.next);
        if (reading.next != state) {
            clock.changes.put(pos.immutable(), reading);
        }
    }

    /** 所有到期的门都已完成采样，此时才发布输出。中途拆下或转向的设备不能被旧结果覆盖 */
    public static void finish(ServerLevel level) {
        SignalClock clock = CLOCKS.get(level);
        if (clock == null) {
            return;
        }
        Set<BlockPos> held = clock.feedback.resolve(level, clock.changes);
        if (clock.changes.isEmpty() && !clock.registers.hasChanges()) {
            return;
        }
        clock.publishing = true;
        try {
            clock.registers.publish(level);
            for (Map.Entry<BlockPos, Reading> entry : clock.changes.entrySet()) {
                BlockPos pos = entry.getKey();
                Reading reading = entry.getValue();
                if (held.contains(pos) || !SapphireSignal.loaded(level, pos)) {
                    continue;
                }
                if (level.getBlockState(pos) == reading.previous) {
                    clock.feedback.remember(pos, reading);
                    reading.device.publish(level, pos, reading.next);
                }
            }
        } finally {
            clock.publishing = false;
            clock.changes.clear();
        }
    }

    /** 移除设备和卸载区块时丢弃旧快照，原版管理已保存的预约刻 */
    public static void forget(ServerLevel level, BlockPos pos) {
        SignalClock clock = CLOCKS.get(level);
        if (clock != null) {
            clock.requested.remove(pos);
            clock.sampled.remove(pos);
            if (!clock.publishing) {
                clock.changes.remove(pos);
            }
            clock.feedback.resume(pos);
        }
    }

    /** 整批门写好后才更新粉线和端口，其他时间拉杆仍然立即生效 */
    public static boolean publishing(ServerLevel level) {
        SignalClock clock = CLOCKS.get(level);
        return clock != null && clock.publishing;
    }

    /** 维度关闭以后不会被快照引用，区块也不会因查询而强制加载 */
    private static SignalClock clock(ServerLevel level) {
        SignalClock clock = CLOCKS.get(level);
        if (clock == null) {
            clock = new SignalClock();
            CLOCKS.put(level, clock);
        }
        return clock;
    }

    /** 保存这个位置的原始方块和计算结果，避免写回时再次读取已变化的邻居 */
    static final class Reading {
        final TimedDevice device;
        final BlockState previous;
        BlockState next;

        /** 只保存不可变的方块状态，不在缓存中持有整个世界 */
        private Reading(ServerLevel level, BlockPos pos, BlockState state, TimedDevice device) {
            this.device = device;
            previous = state;
            next = device.sample(level, pos, state);
        }
    }
}
