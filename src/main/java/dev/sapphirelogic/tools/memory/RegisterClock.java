package dev.sapphirelogic.tools.memory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 每个维度一份待采样清单，空闲的寄存器不参加逐刻运算 */
public final class RegisterClock {
    private Set<BlockPos> waiting = new LinkedHashSet<>();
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

    /** 边缘的线或电源重新出现时，对面区块中原本就加载着的存储单元也要重新对齐 */
    public void borderLoaded(BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (crossesBoundary(pos, side)) {
                loaded(pos.relative(side));
            }
        }
    }

    /** 沿指定方向走一格，检查是否进入相邻区块，负坐标同样按原版分区 */
    static boolean crossesBoundary(BlockPos pos, Direction side) {
        int column = SectionPos.blockToSectionCoord(pos.getX());
        int row = SectionPos.blockToSectionCoord(pos.getZ());
        int nextColumn = SectionPos.blockToSectionCoord(pos.getX() + side.getStepX());
        int nextRow = SectionPos.blockToSectionCoord(pos.getZ() + side.getStepZ());
        return column != nextColumn || row != nextRow;
    }

    /** 同一排的所有通知只处理一次，每一位都读取写回前的输入 */
    public void sample(ServerLevel level) {
        if (waiting.isEmpty()) {
            return;
        }
        // 本轮查到的同排通知直接从旧队列移除，新通知留给下一刻
        Set<BlockPos> batch = waiting;
        waiting = new LinkedHashSet<>();
        while (!batch.isEmpty()) {
            BlockPos pos = batch.iterator().next();
            batch.remove(pos);
            RegisterRow row = RegisterRow.find(level, pos, batch);
            if (row == null) {
                continue;
            }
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
