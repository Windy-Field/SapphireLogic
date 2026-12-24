package dev.sapphirelogic.tools.port;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import java.util.ArrayList;
import java.util.List;

/** 线缆有明确的输出端和输入端，交叉及相邻都不会建立新连接 */
public final class Cable {
    public static final int RANGE = 32;
    public final Endpoint source;
    public final Endpoint target;
    final CableMaterial payment;

    /** 记录实际消耗，创造模式手动拆线时按旧插口确定掉落物 */
    Cable(Endpoint source, Endpoint target, CableMaterial payment) {
        this.source = source;
        this.target = target;
        this.payment = payment;
    }

    /** 转弯不会越出两端围成的矩形，矩形外的地形变化不用检查 */
    boolean mayCross(BlockPos pos) {
        BlockPos first = source.pos;
        BlockPos last = target.pos;
        boolean withinX = pos.getX() >= Math.min(first.getX(), last.getX())
                && pos.getX() <= Math.max(first.getX(), last.getX());
        boolean withinZ = pos.getZ() >= Math.min(first.getZ(), last.getZ())
                && pos.getZ() <= Math.max(first.getZ(), last.getZ());
        return withinX && withinZ;
    }

    /** 也要索引线路中段经过的区块，不能只监听起点和终点 */
    List<ChunkPos> coveredChunks() {
        ChunkPos first = ChunkPos.containing(source.pos);
        ChunkPos last = ChunkPos.containing(target.pos);
        List<ChunkPos> result = new ArrayList<>();
        for (int x = Math.min(first.x(), last.x()); x <= Math.max(first.x(), last.x()); x = x + 1) {
            for (int z = Math.min(first.z(), last.z()); z <= Math.max(first.z(), last.z()); z = z + 1) {
                result.add(new ChunkPos(x, z));
            }
        }
        return result;
    }

    /** 允许玩家从任意一端开始接线 */
    public static String error(Endpoint first, Socket start, Endpoint last, Socket end) {
        if (start == null || end == null) {
            return "missing";
        }
        if (first.pos.equals(last.pos)) {
            return "same";
        }
        if (first.pos.distSqr(last.pos) > RANGE * RANGE) {
            return "far";
        }
        if (start.width != end.width) {
            return "width";
        }
        if (start.input == end.input) {
            return "direction";
        }
        return null;
    }
}
