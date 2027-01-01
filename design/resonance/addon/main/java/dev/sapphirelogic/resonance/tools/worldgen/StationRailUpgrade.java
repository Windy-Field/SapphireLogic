package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.serialization.Codec;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

import java.util.HashSet;
import java.util.Set;

/** 旧末班站只拆原图中的云杉栅栏。保留铜边、灯柱、楼梯和其他场地的方块 */
final class StationRailUpgrade {
    private static final Identifier KEY = Identifier.parse("sapphirelogic_resonance:station_rails_checked");
    private static final AttachmentType<Boolean> CHECKED = AttachmentRegistry.create(KEY, StationRailUpgrade::persist);
    private static final Identifier COPPER_ID = Identifier.parse("minecraft:waxed_cut_copper");
    private static final Identifier FRAME_ID = Identifier.parse("minecraft:waxed_weathered_cut_copper");
    private static final Block COPPER = BuiltInRegistries.BLOCK.getValue(COPPER_ID);
    private static final Block FRAME = BuiltInRegistries.BLOCK.getValue(FRAME_ID);
    private static final int WIDTH = 31;
    private static final int LENGTH = 26;
    private static final int[] SIDES = {-1, 1};
    private final ServerLevel level;
    private final StationLayout deck;
    private final LevelChunk loaded;
    private final boolean centerLoaded;
    private final Set<LevelChunk> inspected = new HashSet<>();

    /** 由实际拼图的底面和旋转方向复原旧图纸的局部坐标 */
    private StationRailUpgrade(ServerLevel level, LevelChunk loaded, ChunkPos anchor, PoolElementStructurePiece piece) {
        this.level = level;
        this.loaded = loaded;
        centerLoaded = loaded.getPos().equals(anchor);
        var box = piece.getBoundingBox();
        int height = box.minY() + ArenaKind.STATION.floorIndex(box.getYSpan());
        BlockPos origin = new BlockPos(anchor.getMinBlockX(), height, anchor.getMinBlockZ());
        deck = new StationLayout(origin, piece.getRotation());
    }

    /** 新生成的场地已经没有栏杆，只在读入旧区块时检查 */
    static void register() {
        ServerChunkEvents.CHUNK_LOAD.register(StationRailUpgrade::onLoad);
    }

    /** 随站台区块存一次检查结果，后续读档时保留管理员另行改建的方块 */
    private static void persist(AttachmentRegistry.Builder<Boolean> builder) {
        builder.persistent(Codec.BOOL);
    }

    /** 只接受自然结构的引用。中心区块最后到达时，顺便补查已载入的邻区 */
    private static void onLoad(ServerLevel level, LevelChunk chunk, boolean generated) {
        if (level.dimension() != Passage.VALLEY || chunk.getAllReferences().isEmpty()) {
            return;
        }
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var station = structures.getValue(ArenaKind.STATION.structure);
        if (station == null) {
            return;
        }
        for (long reference : chunk.getReferencesForStructure(station)) {
            if (generated) {
                chunk.setAttached(CHECKED, true);
                continue;
            }
            ChunkPos anchor = ChunkPos.unpack(reference);
            LevelChunk center = chunk;
            if (!anchor.equals(chunk.getPos())) {
                if (chunk.getAttached(CHECKED) != null) {
                    continue;
                }
                center = level.getChunkSource().getChunkNow(anchor.x(), anchor.z());
            }
            if (center == null) {
                continue;
            }
            var start = center.getStartForStructure(station);
            if (start == null) {
                continue;
            }
            for (var part : start.getPieces()) {
                if (part instanceof PoolElementStructurePiece piece) {
                    var upgrade = new StationRailUpgrade(level, chunk, anchor, piece);
                    upgrade.clearRails();
                }
            }
        }
    }

    /** 只枚举原来布置过栅栏的位置，不扫描整座站或任意高度 */
    private void clearRails() {
        for (int side : SIDES) {
            perimeter(side);
            platform(side);
        }
        for (int east = -14; east <= 14; east = east + 1) {
            int rise = Math.clamp(12 - Math.abs(east), 0, 3);
            clear(east, StationLayout.RISE + rise, 8);
            clear(east, StationLayout.RISE + rise, 12);
        }
        // 同一区块可能横跨高台和桥面，必须等所有位置都查完再登记
        for (LevelChunk chunk : inspected) {
            chunk.setAttached(CHECKED, true);
        }
    }

    /** 外墙剔除原本的灯柱和入口空位 */
    private void perimeter(int side) {
        for (int row = -LENGTH; row <= LENGTH; row = row + 1) {
            if (row % 6 != 0) {
                clear(side * WIDTH, 1, row);
            }
        }
        for (int column = 1; column < WIDTH; column = column + 1) {
            if (column % 6 != 1) {
                clear(side * column, 1, -LENGTH);
                if (column > 6) {
                    clear(side * column, 1, LENGTH);
                }
            }
        }
    }

    /** 左右站、后廊和中站保留原来的通行口 */
    private void platform(int side) {
        int height = StationLayout.RISE;
        for (int row = -11; row <= 13; row = row + 1) {
            clear(side * 30, height, row);
            if (row == -11 || row >= -7 && row <= -2 || row == 6 || row == 7 || row == 13) {
                clear(side * 15, height, row);
            }
        }
        for (int column = 21; column < 30; column = column + 1) {
            clear(side * column, height, -11);
            clear(side * column, height, 13);
        }
        for (int row = -18; row < -10; row = row + 1) {
            clear(side * 14, height, row);
        }
        for (int column = 4; column <= 14; column = column + 1) {
            clear(side * column, height, StationLayout.CENTER_EDGE);
        }
    }

    /** 栏杆和下方的原装承托块必须同时匹配。没有加载的地方等下一次进入再处理 */
    private void clear(int east, int rise, int row) {
        BlockPos point = deck.at(east, row).above(rise);
        LevelChunk target = loaded;
        if (!loaded.getPos().contains(point)) {
            if (!centerLoaded) {
                return;
            }
            target = level.getChunkSource().getChunkNow(point.getX() >> 4, point.getZ() >> 4);
            if (target == null) {
                return;
            }
        }
        if (target.getAttached(CHECKED) != null) {
            return;
        }
        inspected.add(target);
        if (!target.getBlockState(point).is(Blocks.SPRUCE_FENCE)) {
            return;
        }
        var support = target.getBlockState(point.below());
        if (rise == 1) {
            if (!support.is(Blocks.DEEPSLATE_TILES)) {
                return;
            }
        } else if (!support.is(COPPER) && !support.is(FRAME)
                && !support.is(Blocks.POLISHED_BLACKSTONE) && !support.is(Blocks.SMOOTH_STONE)
                && !support.is(Blocks.SEA_LANTERN)) {
            return;
        }
        int flags = Block.UPDATE_SKIP_ALL_SIDEEFFECTS | Block.UPDATE_CLIENTS;
        if (target == loaded) {
            target.setBlockState(point, Blocks.AIR.defaultBlockState(), flags);
        } else {
            level.setBlock(point, Blocks.AIR.defaultBlockState(), flags);
        }
    }
}
