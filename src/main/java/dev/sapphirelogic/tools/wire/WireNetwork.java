package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SignalClock;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 服务端只重算发生变化的蓝晶线，同一轮更新中每段连通线路只计算一次 */
public final class WireNetwork {
    // 单轮会算完整条粉线，仅在外部设备持续反复触发时把剩余通知留给下一刻
    public static final int MAX_UPDATE_ROUNDS = 128;
    private static final WireNetwork INSTANCE = new WireNetwork();
    private static final Set<ServerLevel> updating = new HashSet<>();
    private static final Set<ServerLevel> placing = new HashSet<>();
    private static final Map<ServerLevel, Set<BlockPos>> pending = new WeakHashMap<>();

    /** 大型模板安放期间仍记录变化，在整批就位后交给本刻已有的线路更新队列 */
    public static final class Placement implements AutoCloseable {
        private final ServerLevel level;
        private boolean owner;

        /** 嵌套放置时只有最外层负责恢复正常传播 */
        public Placement(ServerLevel level) {
            this.level = level;
            owner = placing.add(level);
        }

        /** 即使放置中途遇到错误，也不能让这个维度的其他电路停下来 */
        @Override
        public void close() {
            if (owner) {
                placing.remove(level);
                owner = false;
            }
        }
    }

    /** 所有维度共用事件入口，待处理的坐标按世界分开保存 */
    public static void initialize() {
        CrossingBlock.initialize();
        WireEvents.initialize();
        WireLayers.initialize();
        UseBlockCallback.EVENT.register(new PostControls());
        ShockEffect.initialize();
        WireChunks.initialize();
    }

    /** 等方块放稳后再读电平，避免在放置过程中改写另一半门的状态 */
    public static void placed(ServerLevel level, BlockPos pos, BlockState state) {
        // 模板分片可以跨刻安放。新来的端口即使电平没变，也必须通知另一片里已装好的线
        if (state.getBlock() instanceof WirePort && placing.contains(level)) {
            if (state.getBlock() instanceof MemoryBoard) {
                SignalClock.registers(level).loaded(pos);
            }
            markAround(level, pos);
            mark(level, pos.above());
            mark(level, pos.below());
        } else if (SwitchSignals.needsInput(state)) {
            mark(level, pos);
        }
    }

    /** 记录变化的位置，使用不可变坐标，防止游戏重复使用可变坐标时记错位置 */
    static void mark(LevelReader level, BlockPos pos) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel server = (ServerLevel) level;
        Set<BlockPos> changes = pending.get(server);
        if (changes == null) {
            changes = new LinkedHashSet<>();
            pending.put(server, changes);
        }
        changes.add(pos.immutable());
    }

    /** 拆线或改变台阶时，两侧可能变成彼此独立的网络，需要分别检查 */
    public static void markAround(LevelReader level, BlockPos pos) {
        mark(level, pos);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            mark(level, next);
            mark(level, next.above());
            mark(level, next.below());
        }
    }

    /** 拉杆变化和新铺粉末立即沿整条线路传播 */
    static void updateNow(LevelReader level, BlockPos pos) {
        mark(level, pos);
        flush(level);
    }

    /** 断线或切换接线方式时，同时更新分离出来的各个分支 */
    public static void updateAround(LevelReader level, BlockPos pos) {
        markAround(level, pos);
        flush(level);
    }

    /** 通知接收端可能带来新的变化，排队处理可以避免递归调用 */
    static void flush(LevelReader level) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel server = (ServerLevel) level;
        if (placing.contains(server) || SignalClock.publishing(server) || !updating.add(server)) {
            return;
        }
        try {
            WireRecovery.refresh(server);
            int rounds = 0;
            while (pending.containsKey(server) && rounds < MAX_UPDATE_ROUNDS) {
                rounds = rounds + 1;
                Set<BlockPos> changes = pending.remove(server);
                INSTANCE.update(server, changes);
            }
        } finally {
            updating.remove(server);
        }
    }

    /** 同一层沿整条线寻找电源，另一层需要单独检查 */
    private void update(ServerLevel level, Set<BlockPos> changes) {
        Set<WireChannel> visited = new HashSet<>();
        Set<BlockPos> checkedPosts = new HashSet<>();
        Map<BlockPos, BlockPos> receivers = new LinkedHashMap<>();
        for (BlockPos pos : changes) {
            if (!SapphireSignal.loaded(level, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SapphireWireBlock || state.getBlock() instanceof CrossingBlock) {
                updateLine(level, new WireChannel(pos, false), visited, receivers);
                if (state.getBlock() instanceof CrossingBlock) {
                    CrossingBlock.Surface top = state.getValue(CrossingBlock.TOP);
                    if (top == CrossingBlock.Surface.SAPPHIRE) {
                        updateLine(level, new WireChannel(pos, true), visited, receivers);
                    } else if (top == CrossingBlock.Surface.REDSTONE) {
                        CrossingRedstone.refresh(level, pos, receivers);
                    }
                }
            } else if (state.getBlock() instanceof SignalPost) {
                PostLine.update(level, pos, checkedPosts, receivers);
            } else if (state.getBlock() instanceof WirePort) {
                receivers.putIfAbsent(pos, pos);
            } else if (SwitchSignals.needsInput(state)) {
                BlockPos wire = SwitchSignals.activeWire(level, pos);
                if (wire != null) {
                    receivers.putIfAbsent(pos, wire);
                }
            }
        }

        // 等整段线路写完再通知接收端，避免读到一半亮一半暗的中间状态
        for (Map.Entry<BlockPos, BlockPos> update : receivers.entrySet()) {
            BlockPos receiver = update.getKey();
            BlockPos source = update.getValue();
            if (SapphireSignal.loaded(level, receiver) && SapphireSignal.loaded(level, source)) {
                WireEvents.notifyReceiver(level, receiver, source);
            }
        }
    }

    /** 依次展开每段线的出口，同一交叉点从不同层经过时保留两份记录 */
    private void updateLine(ServerLevel level, WireChannel start, Set<WireChannel> visited,
                            Map<BlockPos, BlockPos> receivers) {
        if (!visited.add(start)) {
            return;
        }
        List<WireChannel> line = new ArrayList<>();
        boolean powered = false;
        line.add(start);
        for (int index = 0; index < line.size(); index = index + 1) {
            WireChannel wire = line.get(index);
            BlockState state = level.getBlockState(wire.pos());
            if (!powered && hasSource(level, wire, state)) {
                powered = true;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                WireChannel next = wire.next(level, state, side);
                if (next != null && visited.add(next)) {
                    line.add(next);
                }
            }
        }
        for (WireChannel wire : line) {
            apply(level, wire, powered, receivers);
        }
    }

    /** 只认本层接到的设备输出，忽略相邻粉线保留的旧电平 */
    private boolean hasSource(ServerLevel level, WireChannel wire, BlockState state) {
        BlockPos pos = wire.pos();
        for (Direction side : Direction.values()) {
            if (!wire.accepts(state, side)) {
                continue;
            }
            BlockPos next = pos.relative(side);
            if (!SapphireSignal.loaded(level, next) || !SwitchSignals.suppliesWire(level, next, side)) {
                continue;
            }
            if (!RegisterLanes.separated(level, pos, next, side)) {
                return true;
            }
        }
        return false;
    }

    /** 更新时重新取方块，避免上层的写入覆盖刚刚算出的下层电平 */
    private void apply(ServerLevel level, WireChannel wire, boolean powered, Map<BlockPos, BlockPos> receivers) {
        BlockPos pos = wire.pos();
        BlockState state = level.getBlockState(pos);
        BlockState updated = wire.power(state, powered);
        if (state == updated) {
            return;
        }
        level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (Direction side : Direction.values()) {
            if (!wire.accepts(state, side)) {
                continue;
            }
            BlockPos next = pos.relative(side);
            if (SapphireSignal.loaded(level, next) && SwitchSignals.needsUpdate(level.getBlockState(next))) {
                receivers.put(next, pos);
            }
        }
    }
}
