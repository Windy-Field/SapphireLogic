package dev.sapphirelogic.resonance.tools.arena;

import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

/** 场地由世界的结构记录确定。地基和向外延伸的修坡都不属于战斗范围 */
public final class ArenaSite {
    private static final ArenaKind[] KINDS = ArenaKind.values();
    public final ArenaKind kind;
    public final BlockPos center;
    public final PoolElementStructurePiece piece;
    public final AABB bounds;

    /** 两种场地都把中心对准起始区块的西北角，纵坐标由各自的地坪位置决定 */
    private ArenaSite(ArenaKind kind, StructureStart start, PoolElementStructurePiece piece) {
        this.kind = kind;
        this.piece = piece;
        bounds = AABB.of(piece.getBoundingBox());
        ChunkPos anchor = start.getChunkPos();
        var box = piece.getBoundingBox();
        int height = box.minY() + kind.floorIndex(box.getYSpan());
        center = new BlockPos(anchor.getMinBlockX(), height, anchor.getMinBlockZ());
    }

    /** 查询一格实际落点，用于保护方块和管理员检查 */
    public static ArenaSite at(ServerLevel level, BlockPos pos) {
        return overlapping(level, new AABB(pos));
    }

    /** 同时看实体占用的所有区块，避免中心在外、半个身体却伸进场地 */
    public static ArenaSite overlapping(ServerLevel level, AABB box) {
        if (level.dimension() != Passage.VALLEY) {
            return null;
        }
        int firstX = SectionPos.blockToSectionCoord(box.minX);
        int firstZ = SectionPos.blockToSectionCoord(box.minZ);
        int lastX = SectionPos.blockToSectionCoord(Math.nextDown(box.maxX));
        int lastZ = SectionPos.blockToSectionCoord(Math.nextDown(box.maxZ));
        for (int x = firstX; x <= lastX; x = x + 1) {
            for (int z = firstZ; z <= lastZ; z = z + 1) {
                ArenaSite site = inChunk(level, x, z, box);
                if (site != null) {
                    return site;
                }
            }
        }
        return null;
    }

    /** 旧档认领或重开前，要等场内各区块的实体都已载入，避免把未到场的守卫误判成缺失 */
    public boolean residentsReady(ServerLevel level) {
        var area = piece.getBoundingBox();
        int firstX = SectionPos.blockToSectionCoord(area.minX());
        int lastX = SectionPos.blockToSectionCoord(area.maxX());
        int firstZ = SectionPos.blockToSectionCoord(area.minZ());
        int lastZ = SectionPos.blockToSectionCoord(area.maxZ());
        for (int x = firstX; x <= lastX; x = x + 1) {
            for (int z = firstZ; z <= lastZ; z = z + 1) {
                if (!level.areEntitiesLoaded(ChunkPos.pack(x, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 先看已载入区块的引用，普通野外无需遍历世界里的全部结构 */
    private static ArenaSite inChunk(ServerLevel level, int x, int z, AABB box) {
        var chunk = level.getChunkSource().getChunkNow(x, z);
        if (chunk == null || chunk.getAllReferences().isEmpty()) {
            return null;
        }
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (ArenaKind kind : KINDS) {
            var type = structures.getValue(kind.structure);
            if (type == null || chunk.getReferencesForStructure(type).isEmpty()) {
                continue;
            }
            for (var start : level.structureManager().startsForStructure(x, z, type)) {
                for (var part : start.getPieces()) {
                    if (part instanceof PoolElementStructurePiece piece && AABB.of(piece.getBoundingBox()).intersects(box)) {
                        return new ArenaSite(kind, start, piece);
                    }
                }
            }
        }
        return null;
    }
}
