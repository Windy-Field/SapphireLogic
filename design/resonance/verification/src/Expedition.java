package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** 一次实地检查。只使用定位返回的真实建筑，在本地坐标下核对旋转后的接缝 */
abstract class Expedition extends SiteFrame {
    final FieldVisit visit;
    final BoundingBox bounds;

    /** 模板的水平原点对齐起始区块，地面高度从拼图片段的底部反推 */
    Expedition(FieldVisit visit, SiteSearch search, ChunkPos pos, int depth) {
        this(visit, pos, depth, search.open(pos).getPieces().getLast());
    }

    /** 原版拼图片段位于地基之后，以它的实际底面作为高度基准 */
    private Expedition(FieldVisit visit, ChunkPos pos, int depth, StructurePiece building) {
        super(originAt(pos, building.getBoundingBox(), depth), building.getRotation());
        this.visit = visit;
        this.bounds = building.getBoundingBox();
        System.out.println("WILD SITE " + getClass().getSimpleName() + " " + origin + " " + turn + " " + bounds);
    }

    /** 由各类建筑安排检查和相机位置 */
    abstract void inspect(int time);

    /** 按原点所在区块与模板最低格还原本地坐标系 */
    private static BlockPos originAt(ChunkPos pos, BoundingBox bounds, int depth) {
        return new BlockPos(pos.getMinBlockX(), bounds.minY() + depth, pos.getMinBlockZ());
    }

    /** 观察者跟随建筑朝向，进入未加载的区域只使用正常传送 */
    void view(int x, int y, int z, int lookX, int lookY, int lookZ) {
        String position = pose(x, y, z, lookX, lookY, lookZ);
        visit.command("execute in sapphirelogic:resonance run tp @s " + position);
    }

    /** 移动后的实体仍可能停在模板边界外几格 */
    AABB room() {
        return AABB.of(bounds).inflate(6);
    }

    /** 剧情和解谜箱不能被普通补给规则替换 */
    void cache(int x, int y, int z, String name) {
        CacheCheck.inspect(visit, at(x, y, z), name, null);
    }
}
