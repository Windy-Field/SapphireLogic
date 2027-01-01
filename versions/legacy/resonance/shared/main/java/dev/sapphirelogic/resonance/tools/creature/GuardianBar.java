package dev.sapphirelogic.resonance.tools.creature;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;

import java.util.UUID;

/** 旧版原生首领条自行生成编号，用守卫的编号才能让客户端识别对应的血条刻度 */
final class GuardianBar extends ServerBossEvent {
    private final UUID guardianId;

    /** 每座场地的血条跟随原生守卫，重连后仍能匹配 */
    GuardianBar(ArenaGuardian guardian, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
        super(guardian.getDisplayName(), color, overlay);
        guardianId = guardian.getUUID();
    }

    /** 发送血条消息时使用对应守卫的永久编号 */
    @Override
    public UUID getId() {
        return guardianId;
    }
}
