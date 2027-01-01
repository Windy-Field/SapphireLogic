package dev.sapphirelogic.resonance.tools.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.Structure;

/** 谐振界的表面按四格采样，地标选址直接复用这四个高度，避免每次探测一整列三百多格 */
final class ValleySurface {
    private static final int CELL = 4;
    private static final ResourceKey<NoiseGeneratorSettings> SETTINGS = ResourceKey.create(
            Registries.NOISE_SETTINGS, ResourceLocation.parse("sapphirelogic:resonance"));

    /** 主世界的共鸣遗迹仍然使用原版高度图，不受本维度的山谷公式影响 */
    static int height(Structure.GenerationContext context, int x, int z) {
        var generator = context.chunkGenerator();
        if (!(generator instanceof NoiseBasedChunkGenerator terrain) || !terrain.generatorSettings().is(SETTINGS)) {
            return generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState());
        }
        var columns = context.randomState().router().initialDensityWithoutJaggedness();
        int left = Math.floorDiv(x, CELL) * CELL;
        int north = Math.floorDiv(z, CELL) * CELL;
        double east = (x - left) / (double) CELL;
        double south = (z - north) / (double) CELL;
        double first = between(columns, left, north, east);
        double second = between(columns, left, north + CELL, east);
        double surface = first + (second - first) * south;
        return (int) Math.ceil(surface) - 1;
    }

    /** 在零高度处读取地表与零点的差值，再按格内距离插值 */
    private static double between(DensityFunction columns, int x, int z, double fraction) {
        double left = columns.compute(new DensityFunction.SinglePointContext(x, 0, z));
        if (fraction == 0) {
            return left;
        }
        double right = columns.compute(new DensityFunction.SinglePointContext(x + CELL, 0, z));
        return left + (right - left) * fraction;
    }
}
