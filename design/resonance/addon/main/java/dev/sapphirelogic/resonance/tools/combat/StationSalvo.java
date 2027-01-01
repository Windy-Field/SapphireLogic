package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 一次齐射按人分配追踪弹。每对导弹有自己的预判轨迹，所有弹共用落点占用表 */
final class StationSalvo {
    private final List<BlockPos> marks = new ArrayList<>();
    private final Set<BlockPos> occupied = new HashSet<>();
    private final List<Pair> pairs = new ArrayList<>();
    private int tracking;

    /** 单人保留原有点划阵形，额外玩家只增加追踪弹，固定弹仍只抽一次 */
    void launch(ServerLevel level, StationLayout deck, List<ServerPlayer> selected,
                int count, boolean dash, RandomSource random) {
        clear();
        if (selected.isEmpty()) {
            var fallback = new StationTargets(level, deck, occupied);
            marks.addAll(fallback.plan(deck.at(0, 0), count, dash, random));
            return;
        }
        // 先给每个人脚下留一个位置，避免第一人的预判弹恰好占掉队友的主弹位置
        for (ServerPlayer player : selected) {
            occupied.add(player.blockPosition());
        }
        List<BlockPos> fixed = new ArrayList<>();
        for (ServerPlayer player : selected) {
            BlockPos feet = player.blockPosition();
            if (!marks.contains(feet) && !fixed.contains(feet)) {
                occupied.remove(feet);
            }
            var planner = new StationTargets(level, deck, occupied);
            int size = ListenerVolley.GUIDED_COUNT;
            if (pairs.isEmpty()) {
                size = count;
            }
            List<BlockPos> points = planner.plan(feet, size, dash, random);
            if (points.size() < ListenerVolley.GUIDED_COUNT) {
                continue;
            }
            int index = pairs.size();
            pairs.add(new Pair(player, planner, points));
            occupied.addAll(points);
            if (ListenerVolley.TRACK_TICKS > 0) {
                // 最低三位依次表示第一、第二、第三对导弹是否还在追踪
                tracking = tracking | (1 << index);
            }
            for (int point = 0; point < points.size(); point = point + 1) {
                if (point < ListenerVolley.GUIDED_COUNT) {
                    marks.add(points.get(point));
                } else {
                    fixed.add(points.get(point));
                }
            }
        }
        // 追踪弹在前，固定弹在后。飞行中不改变顺序，客户端就不会把两条弹道接错
        marks.addAll(fixed);
    }

    /** 每对弹只跟随发射时的玩家。有人离开时冻结这一对，其余各对继续预判 */
    boolean steer(ServerLevel level, StationLayout deck, List<ServerPlayer> players, long age) {
        if (tracking == 0) {
            return false;
        }
        if (age >= ListenerVolley.TRACK_TICKS) {
            tracking = 0;
            return true;
        }
        boolean changed = false;
        int remaining = ListenerVolley.FLIGHT - (int) age;
        for (int index = 0; index < pairs.size(); index = index + 1) {
            int bit = 1 << index;
            if ((tracking & bit) == 0) {
                continue;
            }
            Pair pair = pairs.get(index);
            ServerPlayer player = pair.target.find(level);
            if (player == null || !players.contains(player) || !deck.onFoot(player)) {
                tracking = tracking & ~bit;
                changed = true;
            } else if (pair.planner.steer(player.position(), remaining)) {
                move(index, pair.points);
                changed = true;
            }
        }
        return changed;
    }

    /** 所有爆炸和渲染同步都按这份顺序读取落点 */
    List<BlockPos> marks() {
        return marks;
    }

    /** 每一位对应一对导弹，最后一秒统一归零 */
    int tracking() {
        return tracking;
    }

    /** 只移动这一对导弹，不改动其他玩家的落点或额外的固定弹 */
    private void move(int group, List<BlockPos> points) {
        int start = group * ListenerVolley.GUIDED_COUNT;
        for (int index = 0; index < ListenerVolley.GUIDED_COUNT; index = index + 1) {
            occupied.remove(marks.get(start + index));
        }
        for (int index = 0; index < ListenerVolley.GUIDED_COUNT; index = index + 1) {
            BlockPos next = points.get(index);
            marks.set(start + index, next);
            occupied.add(next);
        }
    }

    /** 退场或命中时释放这一轮的目标和预判记录 */
    void clear() {
        pairs.clear();
        marks.clear();
        occupied.clear();
        tracking = 0;
    }

    /** 两枚导弹共享一个目标和一份速度记录，不会借用其他队友的移动方向 */
    private static final class Pair {
        private final StationTarget target;
        private final StationTargets planner;
        private final List<BlockPos> points;

        /** 首弹瞄准脚下，第二枚按同一名玩家的位置变化预测前路 */
        Pair(ServerPlayer player, StationTargets planner, List<BlockPos> points) {
            target = new StationTarget(player);
            this.planner = planner;
            this.points = points;
            planner.startTracking(player.position());
        }
    }
}
