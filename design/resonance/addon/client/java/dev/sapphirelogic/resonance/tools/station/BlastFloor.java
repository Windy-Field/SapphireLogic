package dev.sapphirelogic.resonance.tools.station;

import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** 标出落点这一层真实存在的地板，光带到桥边、井口和高台边就截止 */
final class BlastFloor {
    private static final int REACH = (int) ListenerVolley.REACH;
    private static final int WIDTH = REACH * 2 + 1;
    private final boolean[][] supported = new boolean[WIDTH][WIDTH];
    final BlockPos target;

    /** 每次落点变化只读取一次地面，不随每帧绘制重复检查方块 */
    BlastFloor(ClientLevel level, BlockPos target) {
        this.target = target;
        for (int east = -REACH; east <= REACH; east = east + 1) {
            for (int south = -REACH; south <= REACH; south = south + 1) {
                BlockPos below = target.offset(east, -1, south);
                var floor = level.getBlockState(below);
                supported[east + REACH][south + REACH] = floor.isFaceSturdy(level, below, Direction.UP);
            }
        }
    }

    /** 偏移量以落点所在方格为零，越过边缘的格子不画标线 */
    boolean visible(int east, int south) {
        if (Math.abs(east) > REACH || Math.abs(south) > REACH) {
            return false;
        }
        return supported[east + REACH][south + REACH];
    }
}
