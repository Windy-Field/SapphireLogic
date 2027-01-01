package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 短点分散布置，长划排成一列，追踪时只修正前两枚的落点 */
final class StationTargets {
    private static final int SPREAD = 8;
    private static final int SEARCH_LIMIT = 56;
    private static final int LINE_STEP = 4;
    private static final int DOT_GAP = 7;
    private static final double MAX_HEIGHT = 0.25;
    private static final double MIN_SEPARATION = 2;
    private final ServerLevel level;
    private final StationLayout deck;
    private final Set<BlockPos> claimed;
    private final List<BlockPos> points = new ArrayList<>();
    private final TargetMotion motion = new TargetMotion();
    private BlockPos reserve;
    private int floor;

    /** 每次齐射只在已经加载的站台上找落点 */
    StationTargets(ServerLevel level, StationLayout deck, Set<BlockPos> claimed) {
        this.level = level;
        this.deck = deck;
        this.claimed = claimed;
    }

    /** 长划优先横排，遇到立柱或值班室时改为纵排或平移一格 */
    List<BlockPos> plan(BlockPos aim, int count, boolean dash, RandomSource random) {
        selectFloor(aim);
        int east = deck.east(aim);
        int south = deck.forward(aim);
        if (dash) {
            if (line(east, south, count, 1, 0) || line(east, south, count, 0, 1)) {
                return points;
            }
            for (int shift = 1; shift <= StationLayout.LIMIT_Z; shift = shift + 1) {
                if (line(east, south - shift, count, 1, 0) || line(east, south + shift, count, 1, 0)) {
                    return points;
                }
            }
        }
        scatter(east, south, count, random);
        return points;
    }

    /** 记住第一枚的精确瞄准点，玩家静止时沿用本次点划原有的第二个位置 */
    void startTracking(Vec3 aim) {
        motion.observe(aim);
        reserve = points.get(1).subtract(points.getFirst());
    }

    /** 先找首枚可落地的格子，再由它的移动轨迹推算第二枚，全程不移动其余爆心 */
    boolean steer(Vec3 aim, int remaining) {
        BlockPos feet = BlockPos.containing(aim);
        motion.observe(aim);
        selectFloor(feet);
        BlockPos first = surface(deck.east(feet), deck.forward(feet));
        if (first == null || occupied(first)) {
            return false;
        }
        Vec3 travel = motion.lead(remaining);
        BlockPos second = forecast(first, aim, travel);
        if (second == null) {
            second = points.get(1);
        }
        if (first.equals(second) || first.equals(points.getFirst()) && second.equals(points.get(1))) {
            return false;
        }
        points.set(0, first);
        points.set(1, second);
        return true;
    }

    /** 从预计到达处往回找可见地面，避免越界、落在井里或与固定弹重叠 */
    private BlockPos forecast(BlockPos first, Vec3 aim, Vec3 travel) {
        if (travel.lengthSqr() == 0) {
            BlockPos standby = first.offset(reserve);
            return available(first, standby);
        }
        // 保留首枚在这一格内的小数位置，慢走时也能区分方向和速度
        double distance = Math.max(MIN_SEPARATION, travel.length());
        Vec3 direction = travel.normalize();
        while (distance >= MIN_SEPARATION) {
            BlockPos ahead = BlockPos.containing(aim.add(direction.scale(distance)));
            BlockPos candidate = available(first, ahead);
            if (candidate != null) {
                return candidate;
            }
            distance = distance - 1;
        }
        return null;
    }

    /** 预判落点必须与首枚分开，地面高度仍然按站台真实楼层计算 */
    private BlockPos available(BlockPos first, BlockPos position) {
        if (first.getX() == position.getX() && first.getZ() == position.getZ()) {
            return null;
        }
        BlockPos candidate = surface(deck.east(position), deck.forward(position));
        if (candidate == null || occupied(candidate)) {
            return null;
        }
        return candidate;
    }

    /** 本组的两枚弹可以移动到各自的旧位置，其余固定弹和队友的弹道不能占用同一格 */
    private boolean occupied(BlockPos point) {
        if (point.equals(points.getFirst()) || point.equals(points.get(1))) {
            return false;
        }
        return claimed.contains(point);
    }

    /** 根据玩家所在高度选择地面，高架上的玩家不会把导弹引到下层 */
    private void selectFloor(BlockPos aim) {
        int ground = deck.at(0, 0).getY();
        floor = Math.clamp(aim.getY(), ground, ground + StationLayout.TOP);
    }

    /** 从目标向两端交替排布，忽略被实心方块占据的格子 */
    private boolean line(int east, int south, int count, int across, int along) {
        points.clear();
        BlockPos center = surface(east, south);
        if (center == null || claimed.contains(center)) {
            return false;
        }
        points.add(center);
        int limit = StationLayout.LIMIT_X * 2;
        for (int step = LINE_STEP; step <= limit; step = step + LINE_STEP) {
            int column = across * step;
            int row = along * step;
            add(east + column, south + row, LINE_STEP);
            if (points.size() == count) {
                return true;
            }
            add(east - column, south - row, LINE_STEP);
            if (points.size() == count) {
                return true;
            }
        }
        return false;
    }

    /** 短点之间留出可走的空地。靠近边缘时在站台空旷处补齐数量 */
    private void scatter(int east, int south, int count, RandomSource random) {
        points.clear();
        add(east, south, DOT_GAP);
        for (int attempt = 0; attempt < SEARCH_LIMIT && points.size() < count; attempt = attempt + 1) {
            int column = east + random.nextIntBetweenInclusive(-SPREAD, SPREAD);
            int row = south + random.nextIntBetweenInclusive(-SPREAD, SPREAD);
            add(column, row, DOT_GAP);
        }
        for (int row = -8; row <= 8 && points.size() < count; row = row + LINE_STEP) {
            for (int col = -12; col <= 12 && points.size() < count; col = col + LINE_STEP) {
                add(col, row, DOT_GAP);
            }
        }
    }

    /** 为已有的每个爆心留出间距 */
    private void add(int east, int south, int gap) {
        BlockPos point = surface(east, south);
        if (point == null || claimed.contains(point)) {
            return;
        }
        for (BlockPos chosen : points) {
            if (chosen.distSqr(point) < gap * gap) {
                return;
            }
        }
        points.add(point);
    }

    /** 先找玩家脚下这一层，跨过台阶或在桥上起跳时仍应找到最近的可见路面 */
    private BlockPos surface(int east, int south) {
        BlockPos base = deck.at(east, south);
        if (!deck.onDeck(base) || !SapphireSignal.loaded(level, base)) {
            return null;
        }
        int ground = base.getY();
        for (int step = 0; step <= StationLayout.TOP; step = step + 1) {
            if (floor - step >= ground && clear(base.atY(floor - step))) {
                return base.atY(floor - step);
            }
            if (step > 0 && floor + step <= ground + StationLayout.TOP && clear(base.atY(floor + step))) {
                return base.atY(floor + step);
            }
        }
        return null;
    }

    /** 不把弹体埋进铜牌底座，也不在吊篮井的空处画预警 */
    private boolean clear(BlockPos point) {
        BlockPos below = point.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        if (!level.isEmptyBlock(point.above())) {
            return false;
        }
        var state = level.getBlockState(point);
        var shape = state.getCollisionShape(level, point);
        return shape.isEmpty() || shape.max(Direction.Axis.Y) <= MAX_HEIGHT;
    }
}
