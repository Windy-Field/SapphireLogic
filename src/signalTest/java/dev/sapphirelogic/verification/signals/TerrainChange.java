package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** 只操作检测器下方六十四格处的普通石块，既不碰设备也不修改粉线路径 */
final class TerrainChange extends EdgeDetector {
    private static final int DEPTH = 64;
    private static final int REMOVE_AT = 30;
    private final int count;
    private final int moment;
    private final boolean aligned;
    private final boolean after;

    /** 指定改动的列数、时刻、是否位于粉线正下方以及相对于拉杆操作的先后次序 */
    TerrainChange(String name, int count, int moment, boolean aligned, boolean after) {
        super(name, false, 0, 0, 0);
        this.count = count;
        this.moment = moment;
        this.aligned = aligned;
        this.after = after;
    }

    /** 改动全部指定位置后再统一执行本轮输入，第三次上升沿前清除石块 */
    @Override
    void sampleAll(List<Circuit> boards, int tick) {
        if (tick == moment && !after) {
            stones(boards, true);
        }
        super.sampleAll(boards, tick);
        if (tick == moment && after) {
            stones(boards, true);
        }
        if (tick == REMOVE_AT) {
            stones(boards, false);
        }
    }

    /** 在目标正下方或其旁边放置石头，必须从空气开始，以免碰到其他测试场地 */
    private void stones(List<Circuit> boards, boolean add) {
        for (int index = 0; index < count; index = index + 1) {
            Circuit board = boards.get(index);
            // 各原点同轴至少相距八格，向前两格可以同时避开本台和相邻台的投影
            BlockPos point = board.at(2, 0).below(DEPTH);
            if (aligned) {
                point = board.at(-1, 0).below(DEPTH);
            }
            if (add) {
                if (!board.level.getBlockState(point).isAir()) {
                    throw new IllegalStateException("干扰位置有其他方块 " + point);
                }
                board.level.setBlockAndUpdate(point, Blocks.STONE.defaultBlockState());
            } else {
                board.level.setBlockAndUpdate(point, Blocks.AIR.defaultBlockState());
            }
        }
    }
}
