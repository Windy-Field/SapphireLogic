package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/** 报务员在检修层按整副机身的宽度寻路，不能跨进吊篮井或挤过半身宽的缝 */
public final class StationRoute {
    private static final double STEP = 0.32;
    private static final double ACCELERATION = 0.045;
    private static final double SLOWDOWN = 0.28;
    private static final float TURN_RATE = 8.5F;
    private static final int TRACK_TICKS = 20;
    private static final int STOP_DISTANCE = 6;
    private static final int MAX_VISITS = 384;
    private static final int RECHECK = 8;
    private static final double ARRIVAL = 0.15;
    private static final Direction[] DIRECTIONS = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private final Listener machine;
    private final ArrayDeque<Vec3> route = new ArrayDeque<>();
    private Vec3 destination;
    private long retryAt;
    private double speed;
    private StationTarget pursued;

    /** 搜索记录属于这只守卫，不共享目标或计时器 */
    public StationRoute(Listener machine) {
        this.machine = machine;
    }

    /** 临时换站时清空上一次的转弯点，重新从静止起步 */
    public void start(Vec3 goal) {
        discard();
        destination = goal;
    }

    /** 同一名目标每秒更新一次路线，换人时立即改向。值班室是避险区 */
    public void pursue(ServerLevel level, StationLayout deck, ServerPlayer player, int age) {
        if (!deck.onFoot(player)) {
            discard();
            return;
        }
        if (pursued == null || !pursued.matches(player)) {
            start(deck.pursuit(player.blockPosition()));
            pursued = new StationTarget(player);
        } else if (age % TRACK_TICKS == 0) {
            Vec3 goal = deck.pursuit(player.blockPosition());
            if (!goal.equals(destination)) {
                // 跟着同一个人转向时保留速度，避免追逐中的机身每秒停顿一次
                destination = goal;
                route.clear();
                retryAt = 0;
            }
        }
        if (machine.distanceToSqr(player) <= STOP_DISTANCE * STOP_DISTANCE) {
            speed = 0;
            return;
        }
        advance(level, deck);
    }

    /** 每刻只移动一步。真正到达目标才返回成功，临时被挡住时仍然等待重试 */
    public boolean advance(ServerLevel level, StationLayout deck) {
        if (destination == null) {
            return false;
        }
        Vec3 here = machine.position();
        if (reached(here, destination)) {
            speed = 0;
            return true;
        }
        Vec3 point = next(level, deck, here);
        if (point == null) {
            speed = 0;
            return false;
        }
        Vec3 delta = point.subtract(here);
        double distance = delta.horizontalDistance();
        if (distance < 0.001) {
            return false;
        }
        // 起步时逐渐加速，临近落点时按剩余路程减速，整台机器仍受原版碰撞箱约束
        speed = Math.min(STEP, speed + ACCELERATION);
        speed = Math.min(speed, distance * SLOWDOWN);
        Vec3 step = new Vec3(delta.x / distance * speed, 0, delta.z / distance * speed);
        turn(step);
        machine.move(MoverType.SELF, step);
        return false;
    }

    /** 停靠时也沿最短方向转向队友，切换目标时不会瞬间翻身 */
    public void face(ServerPlayer player) {
        turn(player.position().subtract(machine.position()));
    }

    /** 底盘、头部和机身共用一个转角，前后眼灯始终与机壳对齐 */
    private void turn(Vec3 delta) {
        if (delta.horizontalDistanceSqr() < 0.0001) {
            return;
        }
        float target = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float yaw = Mth.approachDegrees(machine.getYRot(), target, TURN_RATE);
        machine.setYRot(yaw);
        machine.setYBodyRot(yaw);
        machine.setYHeadRot(yaw);
    }

    /** 直路畅通时只做一次整段扫掠检测，受阻再使用有界的 A 星寻路 */
    private Vec3 next(ServerLevel level, StationLayout deck, Vec3 here) {
        while (!route.isEmpty() && reached(here, route.getFirst())) {
            route.removeFirst();
        }
        if (!route.isEmpty() && blocked(level, here, route.getFirst())) {
            route.clear();
        }
        if (route.isEmpty() && level.getGameTime() >= retryAt) {
            retryAt = level.getGameTime() + RECHECK;
            if (clear(level, here, destination)) {
                route.add(destination);
            } else {
                search(level, deck, here, destination);
            }
        }
        return route.peekFirst();
    }

    /** 休眠、合甲和重新载入时丢弃半途路线 */
    public void discard() {
        route.clear();
        destination = null;
        retryAt = 0;
        speed = 0;
        pursued = null;
    }

    /** 只比较检修层的水平距离，最后一小段用实体自己的移动速度收稳 */
    private static boolean reached(Vec3 here, Vec3 goal) {
        return goal.subtract(here).horizontalDistanceSqr() < ARRIVAL * ARRIVAL;
    }

    /** 每次取预计总路程最短的格子，第一次到达目标时回溯转弯点 */
    private void search(ServerLevel level, StationLayout deck, Vec3 here, Vec3 goal) {
        BlockPos start = BlockPos.containing(here);
        BlockPos end = BlockPos.containing(goal);
        PriorityQueue<Step> open = new PriorityQueue<>();
        Map<BlockPos, Step> best = new HashMap<>();
        Step first = new Step(start, null, 0, end);
        open.add(first);
        best.put(start, first);
        int visited = 0;
        while (!open.isEmpty() && visited < MAX_VISITS) {
            Step current = open.remove();
            if (best.get(current.pos) != current) {
                continue;
            }
            visited = visited + 1;
            if (current.pos.equals(end)) {
                remember(current);
                return;
            }
            for (Direction direction : DIRECTIONS) {
                BlockPos pos = current.pos.relative(direction);
                int steps = current.distance + 1;
                Step known = best.get(pos);
                if (known != null && known.distance <= steps) {
                    continue;
                }
                if (!deck.onDeck(pos) || !walkable(level, pos)) {
                    continue;
                }
                Step next = new Step(pos, current, steps, end);
                best.put(pos, next);
                open.add(next);
            }
        }
    }

    /** 把连续的直线合成一步，避免每经过一块地砖都减速、再起步 */
    private void remember(Step step) {
        BlockPos previousDirection = null;
        while (step.previous != null) {
            BlockPos direction = step.pos.subtract(step.previous.pos);
            if (!direction.equals(previousDirection)) {
                route.addFirst(Vec3.atBottomCenterOf(step.pos));
                previousDirection = direction;
            }
            step = step.previous;
        }
    }

    /** 临时出现障碍时重新选路，不把转弯时的斜线切进墙角 */
    private boolean blocked(ServerLevel level, Vec3 here, Vec3 goal) {
        Vec3 offset = goal.subtract(here);
        double part = Math.min(1, 0.45 / offset.horizontalDistance());
        return !clear(level, here, here.add(offset.scale(part)));
    }

    /** 检查整段移动扫过的方块，悬崖、积水和未加载的地面都不通行 */
    private boolean clear(ServerLevel level, Vec3 here, Vec3 goal) {
        Vec3 delta = goal.subtract(here);
        AABB swept = machine.getBoundingBox().expandTowards(delta);
        if (!empty(level, swept)) {
            return false;
        }
        int length = Math.max(1, (int) Math.ceil(delta.horizontalDistance()));
        for (int step = 1; step <= length; step = step + 1) {
            Vec3 point = here.lerp(goal, (double) step / length);
            if (!supported(level, BlockPos.containing(point))) {
                return false;
            }
        }
        return true;
    }

    /** 原版寻路按普通生物考虑台阶，零号只在同一水平面移动，额外核对整个碰撞箱 */
    private boolean walkable(ServerLevel level, BlockPos pos) {
        if (!supported(level, pos)) {
            return false;
        }
        Vec3 delta = Vec3.atBottomCenterOf(pos).subtract(machine.position());
        return empty(level, machine.getBoundingBox().move(delta));
    }

    /** 机身中心下方必须有坚实承重面 */
    private boolean supported(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        if (!SapphireSignal.loaded(level, below)) {
            return false;
        }
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** 先核对四个角的区块，再按原版碰撞形状检查立柱、梁底和围栏 */
    private boolean empty(ServerLevel level, AABB box) {
        for (double east : new double[]{box.minX, box.maxX}) {
            for (double south : new double[]{box.minZ, box.maxZ}) {
                if (!SapphireSignal.loaded(level, BlockPos.containing(east, box.minY, south))) {
                    return false;
                }
            }
        }
        if (!level.getWorldBorder().isWithinBounds(box) || level.containsAnyLiquid(box)) {
            return false;
        }
        return !level.getBlockCollisions(machine, box).iterator().hasNext();
    }

    /** 记录一条候选路径走过的距离，剩余距离取横纵格数之和 */
    private static final class Step implements Comparable<Step> {
        final BlockPos pos;
        final Step previous;
        final int distance;
        final int total;

        /** 只允许水平四向移动，所以估计值不会超过真实绕行距离 */
        Step(BlockPos pos, Step previous, int distance, BlockPos end) {
            this.pos = pos;
            this.previous = previous;
            this.distance = distance;
            total = distance + pos.distManhattan(end);
        }

        /** 总路程相同就先看离目标更近的格子 */
        @Override
        public int compareTo(Step other) {
            if (total == other.total) {
                return Integer.compare(other.distance, distance);
            }
            return Integer.compare(total, other.total);
        }
    }
}
