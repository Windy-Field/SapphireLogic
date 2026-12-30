package dev.sapphirelogic.resonance.check;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 使用真实种子和原版结构筛选器检查大范围候选点。只比边界，不把整张地图写入存档 */
final class SpacingAudit {
    private final ServerLevel level;
    private final ChunkGeneratorStructureState state;
    private final Climate.Sampler climate;
    private final Map<String, Integer> counts = new TreeMap<>();
    private final List<BoundingBox> footprints = new ArrayList<>();
    private int proposals;
    private int excluded;
    private int overlaps;

    /** 固定入口、教学站和示范计算机也加入碰撞检查 */
    SpacingAudit(ServerLevel level) {
        this.level = level;
        this.state = level.getChunkSource().getGeneratorState();
        var caches = SamplerContext.builder().enableCaches().build();
        this.climate = state.randomState().createClimateSampler(caches);
        footprints.add(new BoundingBox(-38, 50, -47, 55, 94, 50));
        footprints.add(new BoundingBox(-60, 248, -45, 60, 310, 60));
        footprints.add(new BoundingBox(208, 248, -48, 304, 310, 48));
    }

    /** 四种网格分别检查相同的入口周边。高空和村庄另检查远方区域 */
    void sample() {
        grid("echo_village", 6);
        grid("countryside", 22);
        grid("low_islands", 12);
        grid("high_islands", 6);
        System.out.println("WILD COVERAGE seed=" + state.getLevelSeed() + " proposals=" + proposals
                + " excluded=" + excluded + " accepted=" + (footprints.size() - 3) + " overlaps=" + overlaps);
        System.out.println("WILD COUNTS " + counts);
        for (String name : new String[]{"echo_village", "tide_court", "tide_station"}) {
            if (counts.getOrDefault(name, 0) < 2) {
                throw new IllegalStateException("没有多个独立落点 " + name);
            }
        }
        if (overlaps != 0) {
            throw new IllegalStateException("发现结构重叠 " + overlaps);
        }
    }

    /** 每个随机分区只核查一个原版候选区块，同时遵守结构组之间的排除区 */
    private void grid(String name, int radius) {
        var key = Identifier.parse("sapphirelogic:ruins/" + name);
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        StructureSet set = registry.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, key));
        var spread = (RandomSpreadStructurePlacement) set.placement();
        for (int x = -radius; x < radius; x = x + 1) {
            for (int z = -radius; z < radius; z = z + 1) {
                int east = x * spread.spacing();
                int south = z * spread.spacing();
                var pos = spread.getPotentialStructureChunk(state.getLevelSeed(), east, south);
                proposals = proposals + 1;
                if (spread.isStructureChunk(state, pos.x(), pos.z())) {
                    inspect(set, pos);
                } else {
                    excluded = excluded + 1;
                }
            }
        }
    }

    /** 由游戏自己判断群系、落差和朝向。包含斜坡的总范围也不能碰到别的建筑 */
    private void inspect(StructureSet set, ChunkPos pos) {
        var generator = level.getChunkSource().getGenerator();
        var templates = level.getStructureTemplateManager();
        var start = set.tryGenerateStartInChunk(generator, level.registryAccess(), state, pos,
                level, templates, level.dimension(), climate);
        if (start == null) {
            return;
        }
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        String path = registry.getKey(start.getStructure()).getPath();
        String name = path.substring(path.lastIndexOf('/') + 1);
        counts.put(name, counts.getOrDefault(name, 0) + 1);
        BoundingBox current = start.getBoundingBox();
        for (BoundingBox earlier : footprints) {
            if (current.intersects(earlier)) {
                System.out.println("WILD OVERLAP " + name + " " + current + " " + earlier);
                overlaps = overlaps + 1;
            }
        }
        footprints.add(current);
    }
}
