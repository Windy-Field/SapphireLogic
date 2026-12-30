package dev.sapphirelogic.resonance.tools.travel;

import dev.sapphirelogic.resonance.content.travel.ResonanceCore;
import dev.sapphirelogic.tools.signal.CrystalClock;
import dev.sapphirelogic.tools.signal.SapphireTorch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 祭坛只有一层三乘三的底座，四条边都能安装振荡器 */
public final class AltarPattern {
    private static final TagKey<Block> CORNERS = TagKey.create(Registries.BLOCK,
            Identifier.parse("sapphirelogic_resonance:altar_corners"));
    private static final int[] SIDES = {-1, 1};

    /** 必须站在门芯中央，飞过、坐骑经过和旁观者都不会启动 */
    public static boolean standing(ServerPlayer player, BlockPos center) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping() || player.isPassenger()) {
            return false;
        }
        if (!player.onGround() || player.getAbilities().flying || !player.blockPosition().below().equals(center)) {
            return false;
        }
        return Math.abs(player.getX() - center.getX() - 0.5) <= 0.45
                && Math.abs(player.getZ() - center.getZ() - 0.5) <= 0.45;
    }

    /** 紫水晶块只能用作装饰，必须装上真正的共鸣门芯 */
    public static boolean isCore(Level level, BlockPos center) {
        return level.getBlockState(center).getBlock() instanceof ResonanceCore;
    }

    /** 只在四条边的中间寻找振荡器，所有旋转共用一套判定 */
    public static BlockPos clock(Level level, BlockPos center) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos position = center.relative(side).above();
            if (level.getBlockState(position).getBlock() instanceof CrystalClock) {
                return position;
            }
        }
        return null;
    }

    /** 返回最先缺少的部件，空字符串表示可以蓄能 */
    public static String problem(Level level, BlockPos center) {
        if (!isCore(level, center)) {
            return "center";
        }
        int clocks = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos edge = center.relative(side);
            if (!level.getBlockState(edge).is(Blocks.POLISHED_DEEPSLATE)) {
                return "edge";
            }
            if (level.getBlockState(edge.above()).getBlock() instanceof CrystalClock) {
                clocks = clocks + 1;
            }
        }
        if (clocks != 1) {
            return "clock";
        }
        for (int x : SIDES) {
            for (int z : SIDES) {
                BlockPos corner = center.offset(x, 0, z);
                if (!level.getBlockState(corner).is(CORNERS)) {
                    return "corner";
                }
                BlockState torch = level.getBlockState(corner.above());
                if (!(torch.getBlock() instanceof SapphireTorch)
                        || torch.getValue(BlockStateProperties.FACING) != Direction.UP) {
                    return "torch";
                }
                if (!torch.getValue(BlockStateProperties.LIT)) {
                    return "unlit";
                }
            }
        }
        return "";
    }
}
