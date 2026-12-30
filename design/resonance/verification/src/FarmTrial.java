package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.HashSet;
import java.util.Set;

/** 仅记录原本成熟的作物。先关闭生物破坏，再让农夫照常工作 */
final class FarmTrial {
    private final ServerLevel valley;
    private final Set<BlockPos> ripe = new HashSet<>();
    private final Set<BlockPos> harvested = new HashSet<>();
    private final Set<BlockPos> young = new HashSet<>();
    private boolean protectedField;

    /** 使用实体农田，测试代码不改写任何一株作物 */
    FarmTrial(ServerLevel valley) {
        this.valley = valley;
    }

    /** 只观察长成的作物，排除普通生长导致的状态变化 */
    void observe(int time) {
        if (time == 8) {
            valley.getGameRules().set(GameRules.MOB_GRIEFING, false, valley.getServer());
            for (BlockPos point : BlockPos.betweenClosed(22, 68, 35, 38, 68, 43)) {
                BlockState state = valley.getBlockState(point);
                if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                    ripe.add(point.immutable());
                }
            }
        }
        for (BlockPos pos : ripe) {
            BlockState state = valley.getBlockState(pos);
            if (state.isAir()) {
                harvested.add(pos);
            } else if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)) {
                harvested.add(pos);
                young.add(pos);
            }
        }
        if (time == 400) {
            protectedField = harvested.isEmpty();
            System.out.println("DAWN NO_GRIEF ripe=" + ripe.size() + " changed=" + harvested.size());
            valley.getGameRules().set(GameRules.MOB_GRIEFING, true, valley.getServer());
        }
    }

    /** 同一格由成熟转为幼苗才算完成一次收获和补种 */
    boolean complete() {
        int soil = 0;
        for (BlockPos pos : BlockPos.betweenClosed(22, 67, 35, 38, 67, 43)) {
            if (valley.getBlockState(pos).is(Blocks.FARMLAND)) {
                soil = soil + 1;
            }
        }
        System.out.println("DAWN FARM harvested=" + harvested.size() + " planted=" + young.size() + " soil=" + soil);
        return protectedField && !young.isEmpty() && soil == 124;
    }
}
