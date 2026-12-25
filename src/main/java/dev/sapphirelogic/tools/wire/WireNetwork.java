package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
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
    private static final Map<ServerLevel, Set<BlockPos>> pending = new WeakHashMap<>();

    /** 所有维度共用事件入口，待处理的坐标按世界分开保存 */
    public static void initialize() {
        WireEvents.initialize();
        WireChunks.initialize();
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
        if (!updating.add(server)) {
            return;
        }
        try {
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

    /** 每个分支先计算电平，再通知周围的设备 */
    private void update(ServerLevel level, Set<BlockPos> changes) {
        Set<BlockPos> visited = new HashSet<>();
        Map<BlockPos, BlockPos> receivers = new LinkedHashMap<>();
        for (BlockPos pos : changes) {
            if (visited.contains(pos) || !SapphireSignal.loaded(level, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SapphireWireBlock) {
                updateLine(level, pos, visited, receivers);
            } else if (state.getBlock() instanceof WirePort) {
                receivers.putIfAbsent(pos, pos);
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

    /** 广度优先搜索整段蓝晶线，找到一个电源后仍要走完所有分支 */
    private void updateLine(ServerLevel level, BlockPos start, Set<BlockPos> visited,
                            Map<BlockPos, BlockPos> receivers) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> line = new ArrayList<>();
        boolean powered = false;
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            line.add(pos);
            if (!powered && hasSource(level, pos)) {
                powered = true;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = WireLayout.wireNeighbor(level, pos, side);
                if (next != null && visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        for (BlockPos pos : line) {
            apply(level, pos, powered, receivers);
        }
    }

    /** 只认相邻设备和端口的输出，忽略线路上一次保存的电平 */
    private boolean hasSource(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (SapphireSignal.loaded(level, next) && SwitchSignals.suppliesWire(level, next, side)) {
                return true;
            }
        }
        return false;
    }

    /** 只改变电平，连接形状不变，无需让线和线之间递归发送更新 */
    private void apply(ServerLevel level, BlockPos pos, boolean powered, Map<BlockPos, BlockPos> receivers) {
        BlockState state = level.getBlockState(pos);
        if (state.getValue(SapphireWireBlock.POWERED) == powered) {
            return;
        }
        BlockState updated = state.setValue(SapphireWireBlock.POWERED, powered);
        level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (SapphireSignal.loaded(level, next) && SwitchSignals.needsUpdate(level.getBlockState(next))) {
                receivers.put(next, pos);
            }
        }
    }
}
