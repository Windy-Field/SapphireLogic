package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** 同一场地最多锁定三名不同队友。按账号轮换起点，不因登录顺序或距离让同一人一直挨打 */
final class TargetRotation {
    static final int LIMIT = 3;
    private UUID previous;

    /** 落锤可以在所有参战者中选取位置 */
    List<ServerPlayer> select(List<ServerPlayer> players) {
        return select(players, null);
    }

    /** 导弹先排除值班室和吊篮里的队友。确定本轮目标后，途中不会临时加人 */
    List<ServerPlayer> select(List<ServerPlayer> players, Predicate<ServerPlayer> eligible) {
        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer player : players) {
            if (eligible == null || eligible.test(player)) {
                candidates.add(player);
            }
        }
        if (candidates.isEmpty()) {
            return List.of();
        }
        candidates.sort(Comparator.comparing(ServerPlayer::getUUID));
        int start = next(candidates);
        int count = Math.min(LIMIT, candidates.size());
        List<ServerPlayer> chosen = new ArrayList<>(count);
        for (int index = 0; index < count; index = index + 1) {
            int slot = (start + index) % candidates.size();
            chosen.add(candidates.get(slot));
        }
        previous = chosen.getFirst().getUUID();
        return chosen;
    }

    /** 一场结束后，下一场不继承上一队的顺序 */
    void clear() {
        previous = null;
    }

    /** 从上次首位目标的下一人开始，原目标已离场时仍能找到后继者 */
    private int next(List<ServerPlayer> candidates) {
        if (previous != null) {
            for (int index = 0; index < candidates.size(); index = index + 1) {
                if (candidates.get(index).getUUID().compareTo(previous) > 0) {
                    return index;
                }
            }
        }
        return 0;
    }
}
