package dev.sapphirelogic.tools.wire;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 服务端只重算发生变化的蓝晶线，同一轮更新中每段连通线路只计算一次 */
public final class WireNetwork implements ServerTickEvents.EndWorldTick {
    // 单轮会算完整条粉线，仅在外部设备持续反复触发时把剩余通知留给下一刻
    public static final int MAX_UPDATE_ROUNDS = 128;
    private static final WireNetwork INSTANCE = new WireNetwork();
    private static final Set<ServerLevel> updating = new HashSet<>();
    private static final Map<ServerLevel, Set<BlockPos>> pending = new WeakHashMap<>();

    /** 所有维度共用事件入口，待处理的坐标按世界分开保存 */
    public static void initialize() {
        ServerTickEvents.END_WORLD_TICK.register(INSTANCE);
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
    private static void flush(LevelReader level) {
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

    /** 区块加载以及形状计算过程中暂存的变化，等方块写入完成再统一处理 */
    @Override
    public void onEndTick(ServerLevel level) {
        flush(level);
    }

    /** 每个分支先计算电平，再通知周围的设备 */
    private void update(ServerLevel level, Set<BlockPos> changes) {
        Set<BlockPos> visited = new HashSet<>();
        Set<BlockPos> receivers = new HashSet<>();
        for (BlockPos pos : changes) {
            if (visited.contains(pos) || !SapphireSignal.loaded(level, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SapphireWireBlock) {
                updateLine(level, pos, visited, receivers);
            } else if (state.getBlock() instanceof WirePort) {
                receivers.add(pos);
            }
        }

        // 等整段线路写完再通知接收端，避免读到一半亮一半暗的中间状态
        for (BlockPos receiver : receivers) {
            BlockState state = level.getBlockState(receiver);
            level.neighborChanged(receiver, state.getBlock(), receiver);
        }
    }

    /** 广度优先搜索整段蓝晶线，找到一个电源后仍要走完所有分支 */
    private void updateLine(ServerLevel level, BlockPos start, Set<BlockPos> visited, Set<BlockPos> receivers) {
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

    /** 电源、开关和逻辑门都通过端口输出，线上的旧值不能使环路自锁 */
    private boolean hasSource(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (SapphireSignal.loaded(level, next) && SapphireSignal.emits(level, next, side.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    /** 只改变电平，连接形状不变，无需让线和线之间递归发送更新 */
    private void apply(ServerLevel level, BlockPos pos, boolean powered, Set<BlockPos> receivers) {
        BlockState state = level.getBlockState(pos);
        if (state.getValue(SapphireWireBlock.POWERED) == powered) {
            return;
        }
        BlockState updated = state.setValue(SapphireWireBlock.POWERED, powered);
        level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (SapphireSignal.loaded(level, next) && level.getBlockState(next).getBlock() instanceof WirePort) {
                receivers.add(next);
            }
        }
    }
}
