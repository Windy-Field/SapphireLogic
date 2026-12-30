package dev.sapphirelogic.resonance.tools.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** 只在生成新区块时整理地基，建筑外沿逐渐接回地表 */
public final class Foundation extends StructurePiece {
    public static final StructurePieceType TYPE = Foundation::new;
    private static final int SOIL_DEPTH = 3;
    private static final int SURFACE_LIMIT = 116;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final int floor;
    private final int margin;

    /** 缓坡也计入建筑边界，否则最外圈的区块不会收到生成请求 */
    Foundation(BoundingBox building, int floor, int margin) {
        super(TYPE, 0, building.inflatedBy(margin, margin, margin));
        this.floor = floor;
        this.margin = margin;
    }

    /** 跨重启继续生成时沿用选址那一刻的地面高度 */
    private Foundation(StructurePieceSerializationContext context, CompoundTag tag) {
        super(TYPE, tag);
        floor = tag.getIntOr("floor", 0);
        margin = tag.getIntOr("margin", 0);
    }

    /** 记录建造参数，原版负责保存占地边界 */
    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("floor", floor);
        tag.putInt("margin", margin);
    }

    /** 无论哪边先生成，都只改当前区块内的列 */
    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunk, ChunkPos position, BlockPos reference) {
        int west = Math.max(chunk.minX(), boundingBox.minX());
        int east = Math.min(chunk.maxX(), boundingBox.maxX());
        int north = Math.max(chunk.minZ(), boundingBox.minZ());
        int south = Math.min(chunk.maxZ(), boundingBox.maxZ());
        for (int x = west; x <= east; x = x + 1) {
            for (int z = north; z <= south; z = z + 1) {
                double weight = influence(x, z);
                if (weight > 0) {
                    shapeColumn(level, x, z, weight);
                }
            }
        }
    }

    /** 用到建筑外框的距离控制填土比例，边角沿圆弧收拢 */
    private double influence(int x, int z) {
        if (margin == 0) {
            return 1.0;
        }
        int horizontal = Math.min(x - boundingBox.minX(), boundingBox.maxX() - x);
        int vertical = Math.min(z - boundingBox.minZ(), boundingBox.maxZ() - z);
        int gapX = Math.max(margin - horizontal, 0);
        int gapZ = Math.max(margin - vertical, 0);
        double distance = Math.hypot(gapX, gapZ);
        if (distance >= margin) {
            return 0;
        }
        double ratio = 1.0 - distance / margin;
        return ratio * ratio * (3.0 - 2.0 * ratio);
    }

    /** 野外地形最高 112 格，天空岛和树冠不能被当作需要削低的山峰 */
    private void shapeColumn(WorldGenLevel level, int x, int z, double weight) {
        int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        if (ground > SURFACE_LIMIT) {
            ground = SURFACE_LIMIT;
            while (ground > level.getMinY() && level.isEmptyBlock(cursor.set(x, ground, z))) {
                ground = ground - 1;
            }
        }
        int top = ground + (int) Math.round((floor - ground) * weight);
        if (top == ground && weight < 1.0) {
            return;
        }
        // 水下填筑从湖床开始，避免出现底下全是水的草皮
        int bed = Math.min(top, ground);
        while (bed > level.getMinY() && !level.getFluidState(cursor.set(x, bed, z)).isEmpty()) {
            bed = bed - 1;
        }
        for (int y = ground; y > top; y = y - 1) {
            level.setBlock(cursor.set(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
        }
        int soil = top - SOIL_DEPTH;
        int base = Math.min(soil, bed);
        for (int y = base; y < top; y = y + 1) {
            Block fill = Blocks.DIRT;
            if (y < soil) {
                fill = Blocks.STONE;
            }
            level.setBlock(cursor.set(x, y, z), fill.defaultBlockState(), FLAGS);
        }
        level.setBlock(cursor.set(x, top, z), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
    }
}
