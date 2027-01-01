package dev.sapphirelogic.resonance.tools.creature;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** 一台守卫只维护自己的参战名单和血条。玩家进出场地后，下一刻就能看到新的结果 */
public final class ArenaAudience {
    private final ArenaGuardian guardian;
    private ServerBossEvent bar;

    /** 每个守卫单独管理连接，不能把同一维度里的其他战斗混进来 */
    ArenaAudience(ArenaGuardian guardian) {
        this.guardian = guardian;
    }

    /** 混合模式下优先取生存和冒险玩家。全员创造时仍可按原有规则演示机关 */
    public List<ServerPlayer> members(ServerLevel level) {
        List<ServerPlayer> nearby = level.getPlayers(guardian::nearby);
        int creative = 0;
        for (ServerPlayer player : nearby) {
            if (player.isCreative()) {
                creative = creative + 1;
            }
        }
        if (creative == 0 || creative == nearby.size()) {
            return nearby;
        }
        List<ServerPlayer> fighters = new ArrayList<>();
        for (ServerPlayer player : nearby) {
            if (!player.isCreative()) {
                fighters.add(player);
            }
        }
        return fighters;
    }

    /** 在当前名单中找最近的一位，名单为空时返回空值 */
    public ServerPlayer closest(List<ServerPlayer> members) {
        return closest(members, null);
    }

    /** 先排除本次技能碰不到的玩家，再比较距离，避免掩体后的人挡掉整轮攻击 */
    public ServerPlayer closest(List<ServerPlayer> members, Predicate<ServerPlayer> eligible) {
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : members) {
            if (eligible != null && !eligible.test(player)) {
                continue;
            }
            double distance = guardian.distanceToSqr(player);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    /** 先移除离场的连接，再更新血量，新来的玩家直接拿到当前阶段的完整血条 */
    public void show(List<ServerPlayer> members) {
        if (members.isEmpty()) {
            hide();
            return;
        }
        if (bar == null) {
            bar = new ServerBossEvent(guardian.getUUID(), guardian.getDisplayName(),
                    guardian.barColor(), BossEvent.BossBarOverlay.PROGRESS);
        }
        for (ServerPlayer viewer : List.copyOf(bar.getPlayers())) {
            // 原版用实体编号判断相等。旧角色要先退场，重生后的同编号角色才能重新收到完整血条
            if (viewer.isRemoved() || !members.contains(viewer)) {
                bar.removePlayer(viewer);
            }
        }
        if (bar.getPlayers().isEmpty()) {
            bar.setName(guardian.getDisplayName());
        }
        if (bar.getColor() != guardian.barColor()) {
            bar.setColor(guardian.barColor());
        }
        bar.setProgress(guardian.healthProgress());
        for (ServerPlayer player : members) {
            bar.addPlayer(player);
        }
    }

    /** 玩家换维度或断线时，立即撤下这台守卫的血条 */
    void leave(ServerPlayer player) {
        if (bar == null) {
            return;
        }
        for (ServerPlayer viewer : bar.getPlayers()) {
            if (viewer == player) {
                bar.removePlayer(viewer);
                return;
            }
        }
    }

    /** 倒下时先显示空血条，退场动画再统一隐藏 */
    void defeated() {
        if (bar != null) {
            bar.setProgress(0);
        }
    }

    /** 难度切换、战斗结束和实体卸载时释放全部观察者 */
    public void hide() {
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }
}
