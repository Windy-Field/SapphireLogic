package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 使用当前世界的选址器和真实群系估计路程，避免拿分区大小代替遗迹之间的实际距离 */
final class SanctumSurvey {
    private static final int REGION_RADIUS = 16;
    private static final int SAMPLE_GAP = 320;
    private static final int SAMPLE_RADIUS = 4;
    private static final Identifier ID = Identifier.parse("sapphirelogic:ruins/resonance_sanctum");
    private final ServerLevel level;
    private final StructureSet sites;
    private final ChunkGeneratorStructureState state;
    private final Climate.Sampler climate;
    private final List<ChunkPos> accepted = new ArrayList<>();

    /** 所有参数均来自当前存档和安装包 */
    SanctumSurvey(ServerLevel level) {
        this.level = level;
        state = level.getChunkSource().getGeneratorState();
        climate = state.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build());
        sites = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(ID);
    }

    /** 遍历分区而不加载整片地图，保留完整的地形、村庄排除和维度条件 */
    void measure() {
        var grid = (RandomSpreadStructurePlacement) sites.placement();
        for (int x = -REGION_RADIUS; x < REGION_RADIUS; x = x + 1) {
            for (int z = -REGION_RADIUS; z < REGION_RADIUS; z = z + 1) {
                ChunkPos chunk = grid.getPotentialStructureChunk(state.getLevelSeed(), x * grid.spacing(), z * grid.spacing());
                if (grid.isStructureChunk(state, chunk.x(), chunk.z())) {
                    inspect(chunk);
                }
            }
        }
        if (accepted.size() < 2) {
            throw new IllegalStateException("大范围选址没有找到多座主世界遗迹");
        }
        List<Integer> lengths = new ArrayList<>();
        for (int x = -SAMPLE_RADIUS; x <= SAMPLE_RADIUS; x = x + 1) {
            for (int z = -SAMPLE_RADIUS; z <= SAMPLE_RADIUS; z = z + 1) {
                lengths.add(nearest(x * SAMPLE_GAP, z * SAMPLE_GAP));
            }
        }
        Collections.sort(lengths);
        BlockPos spawn = level.getRespawnData().pos();
        System.out.println("SANCTUM SURVEY seed=" + state.getLevelSeed() + " spacing=" + grid.spacing()
                + " sites=" + accepted.size() + " samples=" + lengths.size()
                + " spawnDistance=" + nearest(spawn.getX(), spawn.getZ())
                + " median=" + lengths.get(lengths.size() / 2)
                + " p90=" + lengths.get(lengths.size() * 9 / 10) + " max=" + lengths.getLast());
    }

    /** 让同一份主世界地形尝试投放在谐振界，确认专用维度限制生效 */
    private void inspect(ChunkPos pos) {
        var generator = level.getChunkSource().getGenerator();
        var registry = level.registryAccess();
        var templates = level.getStructureTemplateManager();
        var site = sites.tryGenerateStartInChunk(generator, registry, state, pos, level, templates, level.dimension(), climate);
        if (site == null) {
            return;
        }
        var outside = sites.tryGenerateStartInChunk(generator, registry, state, pos, level, templates, Passage.VALLEY, climate);
        if (outside != null) {
            throw new IllegalStateException("主世界遗迹越过维度限制");
        }
        accepted.add(pos);
    }

    /** 比较地表水平直线距离，结果的单位是方块 */
    private int nearest(int x, int z) {
        double closest = Double.MAX_VALUE;
        for (ChunkPos site : accepted) {
            double length = Math.hypot(site.getMinBlockX() - x, site.getMinBlockZ() - z);
            closest = Math.min(closest, length);
        }
        return (int) Math.round(closest);
    }
}
