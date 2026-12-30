package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.function.Predicate;

/** 从原版群系定位和刷怪表出发，找一处不用修改地形就满足生成规则的位置 */
final class HabitatSurvey implements Predicate<Holder<Biome>> {
    private static final int SEARCH_RADIUS = 40;
    private final RandomSource random = RandomSource.create(1324L);
    private final ServerLevel level;
    private final ResourceKey<Biome> home;
    private final EntityType<?> type;
    private final boolean underground;

    /** 按注册名查目标物种和优先检查的群系 */
    HabitatSurvey(ServerLevel level, String species, String region, boolean underground) {
        this.level = level;
        this.underground = underground;
        home = ResourceKey.create(Registries.BIOME, Identifier.parse("sapphirelogic:" + region));
        type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("sapphirelogic_resonance:" + species));
    }

    /** 只将指定谐振界群系作为起点 */
    @Override
    public boolean test(Holder<Biome> biome) {
        return biome.is(home);
    }

    /** 从定位结果向四周找实际地面，切换群系时仍以当前格子的真实生成表为准 */
    boolean inspect() {
        int altitude = 68;
        if (underground) {
            altitude = 4;
        }
        BlockPos origin = new BlockPos(195, altitude, 225);
        var location = level.findClosestBiome3d(this, origin, 2000, 20, 64);
        if (location == null) {
            System.out.println("VALLEY MISSING REGION " + home);
            return false;
        }
        BlockPos center = location.getFirst();
        System.out.println("VALLEY SEARCH " + home.identifier() + " " + center);
        for (BlockPos column : BlockPos.spiralAround(center, SEARCH_RADIUS,
                Direction.EAST, Direction.SOUTH)) {
            if (visitColumn(column.getX(), column.getZ())) {
                return true;
            }
        }
        return false;
    }

    /** 地表只检查最高的不含树叶的支撑面，地下多检查石层内的空腔 */
    private boolean visitColumn(int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (!underground) {
            return eligible(new BlockPos(x, top, z));
        }
        for (int y = Math.min(top - 2, 42); y >= -54; y = y - 1) {
            BlockPos point = new BlockPos(x, y, z);
            if (eligible(point)) {
                return true;
            }
        }
        return false;
    }

    /** 检查脚下空间、真实的怪物或动物生成表、物种规则与碰撞箱 */
    private boolean eligible(BlockPos pos) {
        if (!SpawnPlacements.isSpawnPositionOk(type, level, pos)) {
            return false;
        }
        if (!test(level.getBiome(pos))) {
            return false;
        }
        var generator = level.getChunkSource().getGenerator();
        var table = generator.getMobsAt(level, level.structureManager(), type.getCategory(), pos);
        for (var entry : table.unwrap()) {
            if (entry.value().type() != type) {
                continue;
            }
            boolean allowed = SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.NATURAL, pos, random);
            if (!allowed || !level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                return false;
            }
            System.out.println("VALLEY HABITAT " + BuiltInRegistries.ENTITY_TYPE.getKey(type) + " "
                    + home.identifier() + " " + pos);
            return true;
        }
        return false;
    }
}
