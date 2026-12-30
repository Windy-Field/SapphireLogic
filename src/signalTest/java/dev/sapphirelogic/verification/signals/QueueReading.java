package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.ScheduledTick;

import java.util.Iterator;

/** 只读取游戏自己的待执行方块刻，不改优先级、不移动队列中的任务 */
final class QueueReading {
    private final String label;
    private final int tick;
    private final ScheduledTick<Block> first;
    private final ScheduledTick<Block> second;

    /** 先后查找两只器件各自尚未执行的预约刻 */
    QueueReading(ServerLevel level, String label, int tick, BlockPos firstPos, BlockPos secondPos) {
        this.label = label;
        this.tick = tick;
        this.first = pending(level, firstPos);
        this.second = pending(level, secondPos);
    }

    /** 原版的区块刻容器支持只读遍历，不依赖迭代顺序判断执行先后 */
    private ScheduledTick<Block> pending(ServerLevel level, BlockPos pos) {
        LevelChunkTicks<Block> ticks = (LevelChunkTicks<Block>) level.getChunkAt(pos).getBlockTicks();
        Iterator<ScheduledTick<Block>> iterator = ticks.getAll().iterator();
        while (iterator.hasNext()) {
            ScheduledTick<Block> item = iterator.next();
            if (item.pos().equals(pos)) {
                return item;
            }
        }
        return null;
    }

    /** 只对同一目标刻、同一优先级的两个任务给出排队顺序 */
    String fields() {
        String order = "missing";
        if (first != null && second != null) {
            order = "different";
            if (first.triggerTick() == second.triggerTick() && first.priority() == second.priority()) {
                order = "second";
                if (first.subTickOrder() < second.subTickOrder()) {
                    order = "first";
                }
            }
        }
        return label + "," + tick + "," + order + "," + describe(first) + "," + describe(second);
    }

    /** 记录真实的到期游戏刻和子序号，便于复查原始数据 */
    private String describe(ScheduledTick<Block> item) {
        if (item == null) {
            return ",,";
        }
        return item.triggerTick() + "," + item.priority() + "," + item.subTickOrder();
    }
}
