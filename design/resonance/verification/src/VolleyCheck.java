package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** 用实体同步给客户端的真实落点检查飞行，不从玩家位置推算导弹状态 */
final class VolleyCheck {
    private final FieldVisit visit;
    private final List<BlockPos> initial = new ArrayList<>();
    private final List<BlockPos> locked = new ArrayList<>();
    private long launch = -1;

    /** 同时覆盖总时长不足、刚好和超过一秒的边界 */
    VolleyCheck(FieldVisit visit) {
        this.visit = visit;
        visit.expect(ListenerVolley.trackingTicks(12) == 0, "短于一秒仍然追踪");
        visit.expect(ListenerVolley.trackingTicks(20) == 0, "恰好一秒仍然追踪");
        visit.expect(ListenerVolley.trackingTicks(21) == 1, "超过一秒的首刻没有追踪");
        visit.expect(ListenerVolley.trackingTicks(30) == 10, "一秒半的飞行应当只追踪十刻");
    }

    /** 每刻比较固定弹、追踪弹和已锁定的爆心，进入安全区后不能重新捕获目标 */
    void inspect(Listener boss) {
        if (launch != boss.shots.start()) {
            launch = boss.shots.start();
            copy(boss, initial);
            locked.clear();
        }
        long age = visit.level.getGameTime() - launch;
        visit.expect(boss.shots.count() == initial.size(), "飞行途中弹数变化");
        boolean guiding = boss.shots.tracking(0);
        visit.expect(boss.shots.tracking(1) == guiding, "第二枚导弹未和第一枚同时追踪");
        for (int index = 2; index < initial.size(); index = index + 1) {
            visit.expect(!boss.shots.tracking(index), "固定弹进入追踪状态");
            visit.expect(boss.shots.target(index).equals(initial.get(index)), "固定弹中途改了落点");
        }
        if (age >= ListenerVolley.FLIGHT - 20) {
            visit.expect(!guiding, "最后一秒仍在追踪");
        }
        if (locked.isEmpty() && !guiding) {
            copy(boss, locked);
        }
        if (!locked.isEmpty()) {
            visit.expect(!guiding, "锁定后又开始追踪");
            for (int index = 0; index < locked.size(); index = index + 1) {
                visit.expect(locked.get(index).equals(boss.shots.target(index)), "锁定后落点继续移动");
            }
        }
    }

    /** 比较当前和起飞时的格子，确认每枚追踪弹都实际移动过 */
    boolean moved(Listener boss, int index) {
        return !boss.shots.target(index).equals(initial.get(index));
    }

    /** 起飞和锁定分别留一份独立快照 */
    private void copy(Listener boss, List<BlockPos> positions) {
        positions.clear();
        for (int index = 0; index < boss.shots.count(); index = index + 1) {
            positions.add(boss.shots.target(index));
        }
    }
}
