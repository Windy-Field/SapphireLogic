package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.tools.wire.WireCover;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 骑士撞停后用自己的碰撞箱寻找绕行路线。走到有冲锋空间的地方，再重新瞄准玩家 */
public final class KnightDetour {
    private static final int STEPS = 10;
    private static final int LOOK_AHEAD = 9;
    private static final double SPEED = 0.36;
    private static final double ARRIVAL = 0.08;
    private static final double MARGIN = 0.32;
    private static final int WALK_TICKS = STEPS * 4;
    private final Mob knight;
    private final ArrayDeque<Vec3> route = new ArrayDeque<>();

    /** 每只骑士只保存本次需要走过的几个拐点 */
    public KnightDetour(Mob knight) {
        this.knight = knight;
    }

    /** 只在撞停后检查一次。玩家已经离开柱后时，骑士可直接准备下一次冲锋 */
    public boolean plan(ServerLevel level, BlockPos center, double limit, Vec3 target) {
        route.clear();
        Vec3 start = knight.position();
        // 把脚底抬到盖板上沿进行试算，移动本身仍然使用原版碰撞
        double lift = center.getY() + WireCover.HEIGHT - start.y;
        AABB body = knight.getBoundingBox().move(0, lift, 0);
        var region = body.inflate(STEPS + LOOK_AHEAD, 0, STEPS + LOOK_AHEAD);
        if (!loaded(level, region)) {
            return false;
        }
        List<AABB> obstacles = new ArrayList<>();
        for (var shape : level.getBlockCollisions(knight, region)) {
            obstacles.addAll(shape.toAabbs());
        }
        Vec3 aim = target.subtract(start).horizontal();
        if (clear(body, aim, obstacles)) {
            return false;
        }
        return search(level, center, limit, body, aim, obstacles);
    }

    /** 一次只走向一个落点。途中出现新障碍就停步，不用传送挪过石柱 */
    public boolean walk(int elapsed) {
        if (elapsed > WALK_TICKS || elapsed > 1 && knight.horizontalCollision) {
            route.clear();
        }
        while (!route.isEmpty()) {
            Vec3 offset = route.getFirst().subtract(knight.position()).horizontal();
            double distance = offset.length();
            if (distance < ARRIVAL) {
                route.removeFirst();
                continue;
            }
            double scale = Math.min(SPEED, distance) / distance;
            knight.setDeltaMovement(offset.x * scale, knight.getDeltaMovement().y, offset.z * scale);
            return true;
        }
        knight.setDeltaMovement(Vec3.ZERO);
        return false;
    }

    /** 按步数从近到远试探四个方向。同样远的出口优先选离玩家更近的一侧 */
    private boolean search(ServerLevel level, BlockPos center, double limit, AABB body, Vec3 aim,
                           List<AABB> obstacles) {
        var pending = new ArrayDeque<BlockPos>();
        var previous = new HashMap<BlockPos, BlockPos>();
        pending.add(BlockPos.ZERO);
        previous.put(BlockPos.ZERO, BlockPos.ZERO);
        for (int distance = 1; distance <= STEPS && !pending.isEmpty(); distance = distance + 1) {
            int count = pending.size();
            BlockPos best = null;
            double nearest = Double.MAX_VALUE;
            for (int index = 0; index < count; index = index + 1) {
                BlockPos here = pending.removeFirst();
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos next = here.relative(side);
                    if (previous.containsKey(next) || !floor(level, center, limit, next)) {
                        continue;
                    }
                    Vec3 step = side.getUnitVec3();
                    if (body.move(here).collidedAlongVector(step, obstacles)) {
                        continue;
                    }
                    previous.put(next, here);
                    pending.addLast(next);
                    Vec3 remaining = aim.subtract(Vec3.atLowerCornerOf(next));
                    double gap = remaining.lengthSqr();
                    if (gap < nearest && clear(body.move(next), remaining, obstacles)) {
                        best = next;
                        nearest = gap;
                    }
                }
            }
            if (best != null) {
                remember(best, previous);
                return true;
            }
        }
        return false;
    }

    /** 只要求绕开眼前的障碍，远处的下一根立柱仍能挡住冲锋 */
    private boolean clear(AABB body, Vec3 remaining, List<AABB> obstacles) {
        // 玩家能挤进骑士站不下的柱边，只要能走到双齿枪的攻击范围内就够了
        double distance = remaining.length() - ShieldAttack.RUSH_REACH;
        if (distance <= 0) {
            return true;
        }
        Vec3 line = remaining.normalize().scale(Math.min(distance, LOOK_AHEAD));
        // 给擦过柱角的斜线留一点余量，避免下一次冲锋刚起步就又撞回去
        AABB shoulders = body.inflate(MARGIN, 0, MARGIN);
        return !shoulders.collidedAlongVector(line, obstacles);
    }

    /** 路线只在原来的战斗范围内选点，脚下必须有实地 */
    private boolean floor(ServerLevel level, BlockPos center, double limit, BlockPos offset) {
        Vec3 feet = knight.position().add(Vec3.atLowerCornerOf(offset));
        Vec3 delta = feet.subtract(Vec3.atBottomCenterOf(center));
        if (Math.abs(delta.x) > limit || Math.abs(delta.z) > limit) {
            return false;
        }
        BlockPos below = BlockPos.containing(feet.x, center.getY() - 1, feet.z);
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** 从出口沿来路倒推，依次保存真实的世界坐标 */
    private void remember(BlockPos goal, Map<BlockPos, BlockPos> previous) {
        BlockPos point = goal;
        while (!point.equals(BlockPos.ZERO)) {
            route.addFirst(knight.position().add(Vec3.atLowerCornerOf(point)));
            point = previous.get(point);
        }
    }

    /** 绕行不会为了找路加载场外区块 */
    private boolean loaded(ServerLevel level, AABB region) {
        int left = SectionPos.blockToSectionCoord(region.minX);
        int right = SectionPos.blockToSectionCoord(region.maxX);
        int north = SectionPos.blockToSectionCoord(region.minZ);
        int south = SectionPos.blockToSectionCoord(region.maxZ);
        for (int x = left; x <= right; x = x + 1) {
            for (int z = north; z <= south; z = z + 1) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }
}
