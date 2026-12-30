package dev.sapphirelogic.tools.memory;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 每个维度一份待采样清单，空闲的寄存器不参加逐刻运算 */
public final class RegisterClock {
    private final Set<BlockPos> waiting = new LinkedHashSet<>();
    private final Set<BlockPos> reconnecting = new LinkedHashSet<>();
    private final Set<BlockPos> loading = new LinkedHashSet<>();
    private final List<RegisterRow> changes = new ArrayList<>();

    /** 同一位收到多次通知时只加入一次 */
    public void request(BlockPos pos) {
        waiting.add(pos.immutable());
    }

    /** 新放置或改变接缝后先记住当前时钟，拼接动作不能改写数据 */
    public void reconnect(BlockPos pos) {
        reconnecting.add(pos.immutable());
        request(pos);
    }

    /** 读档后先等附近的线路恢复，再确认整个寄存器的初始电平 */
    public void loaded(BlockPos pos) {
        loading.add(pos.immutable());
        request(pos);
    }

    /** 同一排的所有通知只处理一次，每一位都读取写回前的输入 */
    public void sample(ServerLevel level) {
        if (waiting.isEmpty()) {
            return;
        }
        Set<BlockPos> batch = new LinkedHashSet<>(waiting);
        waiting.clear();
        Set<BlockPos> visited = new LinkedHashSet<>();
        for (BlockPos pos : batch) {
            if (visited.contains(pos)) {
                continue;
            }
            if (!SapphireSignal.loaded(level, pos) || !(level.getBlockState(pos).getBlock() instanceof MemoryBoard)) {
                continue;
            }
            RegisterRow row = RegisterRow.find(level, pos);
            if (row == null) {
                continue;
            }
            // 同一排的其他位置不必再沿接缝查找
            visited.addAll(row.positions());
            if (row.includes(loading)) {
                waiting.add(pos);
            } else if (row.sample(level, row.includes(reconnecting))) {
                changes.add(row);
            }
        }
        reconnecting.clear();
        reconnecting.addAll(loading);
        loading.clear();
    }

    /** 没有变化时信号时钟可以跳过提交阶段 */
    public boolean hasChanges() {
        return !changes.isEmpty();
    }

    /** 和门电路一起提交，接缝在本刻改变时丢弃旧快照 */
    public void publish(ServerLevel level) {
        for (RegisterRow row : changes) {
            if (!row.includes(reconnecting) && !row.includes(loading)) {
                row.publish(level);
            }
        }
        changes.clear();
    }
}
