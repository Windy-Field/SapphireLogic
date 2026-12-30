package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** 装配同一关节上的铜甲时，错开朝向相同又覆盖彼此的面，防止两种纹理抢占同一个像素 */
final class PlateSpacing {
    private static final float LAYER_STEP = 0.0625F;
    private static final double MIN_GAP = 0.025;
    private static final double EDGE = 0.001;
    private final List<AABB> pieces = new ArrayList<>();

    /** 从原始尺寸开始找最近的空层，只移动顶点，不改变原来的纹理取样范围 */
    CubeDeformation place(float x, float y, float z, float width, float height, float depth) {
        AABB original = new AABB(x, y, z, x + width, y + height, z + depth);
        float gap = 0;
        AABB next = original;
        while (overlaps(next)) {
            gap = gap + LAYER_STEP;
            next = original.inflate(gap);
        }
        pieces.add(next);
        if (gap == 0) {
            return CubeDeformation.NONE;
        }
        return new CubeDeformation(gap);
    }

    /** 边缘恰好拼在一起的部分不用分层，例如盾牌上一笔接一笔的闪电 */
    private boolean overlaps(AABB next) {
        AABB inside = next.deflate(EDGE);
        for (AABB piece : pieces) {
            if (!inside.intersects(piece)) {
                continue;
            }
            if (close(next.minX, piece.minX) || close(next.maxX, piece.maxX)) {
                return true;
            }
            if (close(next.minY, piece.minY) || close(next.maxY, piece.maxY)) {
                return true;
            }
            if (close(next.minZ, piece.minZ) || close(next.maxZ, piece.maxZ)) {
                return true;
            }
        }
        return false;
    }

    /** 给远处观察和斜着看时的深度误差留出余量 */
    private boolean close(double first, double second) {
        return Math.abs(first - second) < MIN_GAP;
    }
}
