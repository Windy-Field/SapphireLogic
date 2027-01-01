package dev.sapphirelogic.resonance.tools.travel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** 只寻找已有的安全地面，不清除树木、方块或玩家的建筑 */
public final class SafeLanding {
    private static final int RANGE = 6;
    private static final int HEIGHT = 5;

    /** 出生点允许铺地毯和薄雪，沿用原版起床时的碰撞检查，保留脚下的实际高度 */
    static Vec3 spawn(ServerLevel level, BlockPos feet) {
        if (!level.isLoaded(feet) || !level.isInWorldBounds(feet.above()) || !level.isInWorldBounds(feet.below())) {
            return null;
        }
        if (AltarPattern.isCore(level, feet.below()) || !level.getFluidState(feet).isEmpty()
                || !level.getFluidState(feet.above()).isEmpty()) {
            return null;
        }
        Vec3 point = DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, feet, true);
        if (point == null || !free(level, point)) {
            return null;
        }
        return point;
    }

    /** 祭坛、重生点和升降台共用真实玩家碰撞箱，同刻后来的人继续找相邻空位 */
    public static boolean free(ServerLevel level, Vec3 point) {
        var bounds = EntityTypes.PLAYER.getDimensions().makeBoundingBox(point);
        return level.getEntitiesOfClass(Player.class, bounds, SafeLanding::occupiesSpace).isEmpty();
    }

    /** 旁观者不占位置，已移除的旧连接也不影响重新落地 */
    private static boolean occupiesSpace(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isRemoved();
    }

    /** 优先选同一层，传送台附近被封住时才检查周围露天的地面 */
    public static BlockPos find(ServerLevel level, BlockPos center) {
        BlockPos nearby = near(level, center);
        if (nearby != null) {
            return nearby;
        }
        return surface(level, center);
    }

    /** 回程门只在近处找落脚点，不能越过封闭的屋顶把玩家放到山顶 */
    static BlockPos near(ServerLevel level, BlockPos center) {
        for (int radius = 0; radius <= RANGE; radius = radius + 1) {
            for (int height = 0; height <= HEIGHT; height = height + 1) {
                BlockPos site = edge(level, center.above(height), radius);
                if (site != null) {
                    return site;
                }
                if (height > 0) {
                    site = edge(level, center.below(height), radius);
                    if (site != null) {
                        return site;
                    }
                }
            }
        }
        return null;
    }

    /** 一圈只看外沿，避免反复检查内侧的格子 */
    private static BlockPos edge(ServerLevel level, BlockPos center, int radius) {
        for (int east = -radius; east <= radius; east = east + 1) {
            for (int south = -radius; south <= radius; south = south + 1) {
                if (Math.max(Math.abs(east), Math.abs(south)) != radius) {
                    continue;
                }
                BlockPos feet = center.offset(east, 0, south);
                if (clear(level, feet)) {
                    return feet;
                }
            }
        }
        return null;
    }

    /** 村庄或世界出生点附近没有平地时，用高度图寻找地表 */
    private static BlockPos surface(ServerLevel level, BlockPos center) {
        for (BlockPos.MutableBlockPos pos : BlockPos.spiralAround(center, RANGE, Direction.EAST, Direction.SOUTH)) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockPos floor = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
            if (clear(level, floor)) {
                return floor.immutable();
            }
        }
        return null;
    }

    /** 双脚到头顶保持空旷，脚下要能承重，避开伤害方块和世界边界 */
    private static boolean clear(ServerLevel level, BlockPos feet) {
        if (!level.isLoaded(feet) || !level.getWorldBorder().isWithinBounds(feet)) {
            return false;
        }
        if (!level.isInWorldBounds(feet.above()) || !level.isInWorldBounds(feet.below())) {
            return false;
        }
        if (!level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) {
            return false;
        }
        BlockPos ground = feet.below();
        BlockState floor = level.getBlockState(ground);
        // 回程应落在祭坛旁，不能一到达就触发下一趟传送
        if (AltarPattern.isCore(level, ground)) {
            return false;
        }
        if (floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS) || !floor.getFluidState().isEmpty()) {
            return false;
        }
        return floor.isFaceSturdy(level, ground, Direction.UP) && free(level, Vec3.atBottomCenterOf(feet));
    }
}
