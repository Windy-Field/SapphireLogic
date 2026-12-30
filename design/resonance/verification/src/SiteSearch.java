package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** 调用与原版定位命令相同的接口，用存档内真正的结构记录核对结果 */
final class SiteSearch {
    private final ServerLevel level;
    private final Holder<Structure> site;

    /** 名称只写结构在 ruins 下的路径 */
    SiteSearch(ServerLevel level, String name) {
        this.level = level;
        var id = Identifier.parse("sapphirelogic:ruins/" + name);
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        site = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE, id));
    }

    /** 在指定坐标附近找落点，不触发任何教学站的建造函数 */
    ChunkPos find(int x, int z) {
        BlockPos start = new BlockPos(x, 68, z);
        var generator = level.getChunkSource().getGenerator();
        var found = generator.findNearestMapStructure(level, HolderSet.direct(site), start, 32, false);
        if (found == null) {
            throw new IllegalStateException("定位失败 " + site + " " + start);
        }
        return ChunkPos.containing(found.getFirst());
    }

    /** 按图纸最高一层反推地面零点，不能再把地下计时室当作一层地基 */
    int forgeDepth(ChunkPos position) {
        var box = open(position).getPieces().getLast().getBoundingBox();
        return box.getYSpan() - 27;
    }

    /** 按中间机柜的位置区分两种锻场，高炉版还要覆盖结构旋转 */
    ChunkPos forge(boolean kiln) {
        int boardX = -2;
        if (kiln) {
            boardX = 2;
        }
        for (int area = 0; area <= 18; area = area + 1) {
            ChunkPos chunk = find(2200 * area, -1600 * area);
            var start = read(chunk, ChunkStatus.STRUCTURE_STARTS);
            var piece = start.getPieces().getLast();
            var rotation = piece.getRotation();
            if (kiln && rotation == Rotation.NONE) {
                continue;
            }
            int floor = piece.getBoundingBox().maxY() - 26;
            var origin = new BlockPos(chunk.getMinBlockX(), floor, chunk.getMinBlockZ());
            var board = origin.offset(new BlockPos(boardX, 2, -22).rotate(rotation));
            var terminal = level.getBlockState(board).getBlock();
            if (terminal instanceof MemoryBoard || terminal instanceof SignalPost) {
                return chunk;
            }
        }
        throw new IllegalStateException("没有找到指定类型的锻场");
    }

    /** 正式到访时按游戏正常流程生成地形和结构 */
    StructureStart open(ChunkPos position) {
        return read(position, ChunkStatus.FULL);
    }

    /** 抽样时可以只查结构记录，不必生成候选区块里的地形和生物 */
    StructureStart read(ChunkPos position, ChunkStatus stage) {
        var chunk = level.getChunk(position.x(), position.z(), stage);
        var record = chunk.getStartForStructure(site.value());
        if (record == null || record.getPieces().isEmpty()) {
            throw new IllegalStateException("缺少结构记录 " + site + " " + position);
        }
        return record;
    }
}
