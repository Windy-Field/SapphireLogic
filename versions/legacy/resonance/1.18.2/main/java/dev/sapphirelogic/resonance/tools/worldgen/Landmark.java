package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.StructureFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PieceGenerator;
import net.minecraft.world.level.levelgen.structure.pieces.PieceGeneratorSupplier;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.Optional;

/** 1.18.2 把地标的生成器和每座建筑的配置分开登记。同一份模板决定建筑和保护区的边界 */
public final class Landmark implements FeatureConfiguration {
    private static final Codec<Landmark> CODEC = RecordCodecBuilder.create(Landmark::definition);
    private final Holder<StructureTemplatePool> pool;
    private final BlockPos corner;
    private final Plot plot;
    private final int clearance;
    private final Optional<ResourceKey<Level>> dimension;

    /** 起始池提供建筑模板，角点相对选址中心，净空半径为教学村留出空间 */
    private Landmark(Holder<StructureTemplatePool> pool, BlockPos corner, Plot plot,
                     int clearance, Optional<ResourceKey<Level>> dimension) {
        this.pool = pool;
        this.corner = corner;
        this.plot = plot;
        this.clearance = clearance;
        this.dimension = dimension;
    }

    /** 原版生成阶段也需要登记，否则已找到的地标无法落到区块中 */
    public static void register(ResourceLocation id) {
        var feature = new StructureFeature<>(CODEC, Landmark::choose);
        StructureFeature.register(id.toString(), feature, GenerationStep.Decoration.SURFACE_STRUCTURES);
    }

    /** 让地表植物避开建筑，空中平台下方仍可长树 */
    public boolean protectsGround() {
        return plot.protectsGround();
    }

    /** 为每个候选区块固定一次转向和模板，查询位置和实际生成的结果保持一致 */
    private static Optional<PieceGenerator<Landmark>> choose(PieceGeneratorSupplier.Context<Landmark> context) {
        Landmark site = context.config();
        var height = context.heightAccessor();
        if (site.dimension.isPresent() && height instanceof Level level && level.dimension() != site.dimension.get()) {
            return Optional.empty();
        }
        int east = context.chunkPos().getMinBlockX();
        int south = context.chunkPos().getMinBlockZ();
        if (Math.abs(east) < site.clearance && Math.abs(south) < site.clearance) {
            return Optional.empty();
        }

        var random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(context.seed(), context.chunkPos().x, context.chunkPos().z);
        Rotation turn = Rotation.getRandom(random);
        var templates = context.structureManager();
        var building = site.pool.value().getRandomTemplate(random);
        BlockPos start = new BlockPos(east, 0, south).offset(site.corner.rotate(turn));
        BoundingBox area = building.getBoundingBox(templates, start, turn);
        var ground = site.plot.height(context, area, random);
        if (ground.isEmpty()) {
            return Optional.empty();
        }

        int floor = ground.getAsInt();
        var biome = context.chunkGenerator().getNoiseBiome(
                QuartPos.fromBlock(east), QuartPos.fromBlock(floor), QuartPos.fromBlock(south));
        if (!context.validBiome().test(biome)) {
            return Optional.empty();
        }
        BlockPos position = start.above(floor);
        BoundingBox bounds = building.getBoundingBox(templates, position, turn);
        if (bounds.minY() < height.getMinBuildHeight() || bounds.maxY() >= height.getMaxBuildHeight()) {
            return Optional.empty();
        }
        var piece = new PoolElementStructurePiece(templates, building, position, 1, turn, bounds);
        return Optional.of(new Placement(piece, floor));
    }

    /** 由原版构造器把结构配置从数据包读入并保留在世界注册表中 */
    private static App<RecordCodecBuilder.Mu<Landmark>, Landmark> definition(RecordCodecBuilder.Instance<Landmark> fields) {
        var pool = StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(Landmark::pool);
        var offset = BlockPos.CODEC.fieldOf("corner").forGetter(Landmark::corner);
        var terrain = Plot.CODEC.fieldOf("plot").forGetter(Landmark::plot);
        var reserve = Codec.intRange(0, 4096).fieldOf("clearance").forGetter(Landmark::clearance);
        var worlds = ResourceKey.codec(Registry.DIMENSION_REGISTRY).optionalFieldOf("dimension").forGetter(Landmark::dimension);
        return fields.group(pool, offset, terrain, reserve, worlds).apply(fields, Landmark::new);
    }

    /** 用注册表引用保存模板池 */
    private Holder<StructureTemplatePool> pool() {
        return pool;
    }

    /** 未旋转时第一块方块的偏移量 */
    private BlockPos corner() {
        return corner;
    }

    /** 地面、水面或空中建筑的选址规则 */
    private Plot plot() {
        return plot;
    }

    /** 离开原点多少格后允许生成 */
    private int clearance() {
        return clearance;
    }

    /** 跨世界共享群系时限定建筑的所属世界 */
    private Optional<ResourceKey<Level>> dimension() {
        return dimension;
    }

    /** 选址通过后才交给原版生成，地基和模板在同一次结构记录中保存 */
    private static final class Placement implements PieceGenerator<Landmark> {
        private final PoolElementStructurePiece building;
        private final int floor;

        /** 记录本次已选定的模板和标高，后续不再消耗随机数 */
        private Placement(PoolElementStructurePiece building, int floor) {
            this.building = building;
            this.floor = floor;
        }

        /** 陆地建筑先整平地面，随后按区块安放房间和原生守卫 */
        @Override
        public void generatePieces(StructurePiecesBuilder pieces, PieceGenerator.Context<Landmark> context) {
            Plot plot = context.config().plot;
            if (plot.needsGround()) {
                pieces.addPiece(new Foundation(building.getBoundingBox(), floor, plot.margin()));
            }
            pieces.addPiece(building);
        }
    }
}
