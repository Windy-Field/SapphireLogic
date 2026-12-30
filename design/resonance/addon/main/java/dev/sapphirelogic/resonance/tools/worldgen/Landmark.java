package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.Optional;
import java.util.function.Predicate;

/** 区块由原版按种子选择，地形合适时才把完整建筑交给原版拼图系统 */
public final class Landmark extends Structure {
    private static final MapCodec<Landmark> CODEC = RecordCodecBuilder.mapCodec(Landmark::definition);
    public static final StructureType<Landmark> TYPE = Landmark::codec;

    private final Holder<StructureTemplatePool> pool;
    private final BlockPos corner;
    private final Plot plot;
    private final int clearance;
    private final Optional<ResourceKey<Level>> dimension;

    /** 角点相对本地原点记录，旋转时保持河道、桥面和电路线的相对位置 */
    private Landmark(StructureSettings settings, Holder<StructureTemplatePool> pool, BlockPos corner,
                     Plot plot, int clearance, Optional<ResourceKey<Level>> dimension) {
        super(settings);
        this.pool = pool;
        this.corner = corner;
        this.plot = plot;
        this.clearance = clearance;
        this.dimension = dimension;
    }

    /** 其他模组也能使用原版群系，只有目标维度一致时才允许生成指定的地标 */
    @Override
    public StructureStart generate(Holder<Structure> selected, ResourceKey<Level> world,
                                   HolderGetter.Provider registries, ChunkGenerator generator,
                                   BiomeSource biomes, Climate.Sampler climate, RandomState state,
                                   StructureTemplateManager templates, long seed, ChunkPos chunk,
                                   LevelHeightAccessor height, Predicate<Holder<Biome>> eligible) {
        if (dimension.isPresent() && !dimension.get().equals(world)) {
            return null;
        }
        return super.generate(selected, world, registries, generator, biomes, climate,
                state, templates, seed, chunk, height, eligible);
    }

    /** 先保护入口和教学区，再按模板旋转后的实际占地采样 */
    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int east = context.chunkPos().getMinBlockX();
        int south = context.chunkPos().getMinBlockZ();
        if (Math.abs(east) < clearance && Math.abs(south) < clearance) {
            return Optional.empty();
        }

        Rotation turn = Rotation.getRandom(context.random());
        var templates = context.structureTemplateManager();
        var building = pool.value().getRandomTemplate(context.random());
        BlockPos center = new BlockPos(east, 0, south);
        BlockPos start = center.offset(corner.rotate(turn));
        BoundingBox area = building.getBoundingBox(templates, start, turn);
        var height = plot.height(context, area);
        if (height.isEmpty()) {
            return Optional.empty();
        }

        int floor = height.getAsInt();
        BlockPos origin = center.above(floor);
        BlockPos position = start.above(floor);
        BoundingBox bounds = building.getBoundingBox(templates, position, turn);
        if (bounds.minY() < context.heightAccessor().getMinY() || bounds.maxY() > context.heightAccessor().getMaxY()) {
            return Optional.empty();
        }

        // 先铺地基，后放原版拼图。每个区块只写入自己负责的那一片
        StructurePiecesBuilder pieces = new StructurePiecesBuilder();
        if (plot.needsGround()) {
            pieces.addPiece(new Foundation(bounds, floor, plot.margin()));
        }
        var structure = new PoolElementStructurePiece(templates, building, position, 1,
                turn, bounds, LiquidSettings.IGNORE_WATERLOGGING);
        pieces.addPiece(structure);
        return Optional.of(new GenerationStub(origin, Either.right(pieces)));
    }

    /** 只有接触地表的建筑需要给树冠和晶簇让路 */
    public boolean protectsGround() {
        return plot.protectsGround();
    }

    /** 原版从结构注册表读取这个类型 */
    @Override
    public StructureType<?> type() {
        return TYPE;
    }

    /** 返回与数据包对应的结构读写规则 */
    private static MapCodec<Landmark> codec() {
        return CODEC;
    }

    /** 读取原版共同设置、拼图池、相对角点、选址规则和入口净空 */
    private static App<RecordCodecBuilder.Mu<Landmark>, Landmark> definition(RecordCodecBuilder.Instance<Landmark> fields) {
        var start = StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(Landmark::pool);
        var offset = BlockPos.CODEC.fieldOf("corner").forGetter(Landmark::corner);
        var terrain = Plot.CODEC.fieldOf("plot").forGetter(Landmark::plot);
        var reserve = Codec.intRange(0, 4096).fieldOf("clearance").forGetter(Landmark::clearance);
        var worlds = ResourceKey.codec(Registries.DIMENSION).optionalFieldOf("dimension").forGetter(Landmark::dimension);
        return fields.group(settingsCodec(fields), start, offset, terrain, reserve, worlds).apply(fields, Landmark::new);
    }

    /** 保存用于选取模型的拼图池 */
    private Holder<StructureTemplatePool> pool() {
        return pool;
    }

    /** 保存模板相对地坪的偏移 */
    private BlockPos corner() {
        return corner;
    }

    /** 保存选址条件 */
    private Plot plot() {
        return plot;
    }

    /** 未指定维度时沿用原有地标的群系限制 */
    private Optional<ResourceKey<Level>> dimension() {
        return dimension;
    }

    /** 保存与固定入口的最小距离 */
    private int clearance() {
        return clearance;
    }
}
