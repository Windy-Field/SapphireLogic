package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/** 高大的铃树和晶簇避开已经规划建筑的区块，普通花草仍可生长 */
public final class OutsideBuildings implements PlacementFilter {
    public static final MapCodec<OutsideBuildings> CODEC = MapCodec.unit(new OutsideBuildings());

    /** 各个群系使用同一种无状态的间距检查 */
    private OutsideBuildings() {
    }

    /** 只查当前区块的结构索引，避免生成一棵树时额外加载相邻区块 */
    @Override
    public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
        var chunk = context.level().getChunk(origin);
        for (var site : chunk.getAllReferences().keySet()) {
            if (site instanceof Landmark landmark && landmark.protectsGround()) {
                return false;
            }
        }
        return true;
    }

    /** 该筛选条件没有其他参数 */
    @Override
    public MapCodec<OutsideBuildings> codec() {
        return CODEC;
    }
}
