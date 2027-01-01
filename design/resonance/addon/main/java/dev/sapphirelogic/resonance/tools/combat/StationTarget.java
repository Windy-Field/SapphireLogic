package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.lang.ref.WeakReference;

/** 一次发射只追踪当时的玩家对象，重生和重连都要重新瞄准 */
final class StationTarget {
    private final WeakReference<ServerPlayer> original;

    /** 不持有已下线的角色，服务器仍在管理的玩家会一直有效 */
    StationTarget(ServerPlayer player) {
        original = new WeakReference<>(player);
    }

    /** 原版重生会沿用账号和实体编号，只有比较对象本身才能分清前后两条命 */
    boolean matches(ServerPlayer player) {
        return original.get() == player;
    }

    /** 换维度、死亡和退出都结束追踪，不把旧钩或导弹转给队友 */
    ServerPlayer find(ServerLevel level) {
        ServerPlayer player = original.get();
        if (player == null || player.level() != level || player.isRemoved() || player.hasDisconnected()) {
            return null;
        }
        if (!player.isAlive() || player.isSpectator() || level.getEntity(player.getId()) != player) {
            return null;
        }
        return player;
    }
}
