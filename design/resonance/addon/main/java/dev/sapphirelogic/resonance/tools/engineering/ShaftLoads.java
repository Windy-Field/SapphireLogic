package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/** 同一水轮两侧的发电机共用一份功率，加接机器不会凭空增加总发电量 */
public final class ShaftLoads {
    private final List<BlockPos> positions = new ArrayList<>();
    private final List<Load> active = new ArrayList<>();
    private int first;

    /** 只负责需要分配的负载，普通磨机和传动轴无须实现 */
    public interface Load {
        /** 断开、制动或已满时不占份额 */
        boolean needsPower();

        /** 返回本次实际接收量，未用完的份额可以继续分配 */
        int offer(int available);
    }

    /** 只有结构复核时才走完整条轴。空载水轮在两次复核之间不再搜索 */
    public void locate(ServerLevel level, BlockPos hub, Direction.Axis axis) {
        positions.clear();
        Transmission.visit(level, hub, axis, this::remember);
    }

    /** 按等额分配，除不尽的部分轮流交给不同机器 */
    public void share(ServerLevel level, int budget) {
        if (positions.isEmpty()) {
            return;
        }
        for (BlockPos pos : positions) {
            if (!SapphireSignal.loaded(level, pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof Load receiver && receiver.needsPower()) {
                active.add(receiver);
            }
        }
        int size = active.size();
        if (size == 0) {
            return;
        }
        int remaining = budget;
        for (int index = 0; index < size; index = index + 1) {
            Load load = active.get((first + index) % size);
            int slots = size - index;
            int offer = Math.ceilDiv(remaining, slots);
            remaining = remaining - load.offer(offer);
        }
        first = (first + 1) % size;
        active.clear();
    }

    /** 跨刻只保存坐标，避免引用已经卸载的方块实体 */
    private void remember(MachineEntity unit) {
        if (unit instanceof Load) {
            positions.add(unit.getBlockPos());
        }
    }
}
