package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** 退出再进入同一个临时世界，检查实际存档中的时间和守卫登记 */
final class ReturnVisit {
    private static final int LOAD_LIMIT = 500;
    private static final int TOLERANCE = 4;
    private final UUID resident;
    private final long day;
    private final long tick;
    private int waited;

    /** 只保留值，退出后不再引用旧服务器、玩家或实体对象 */
    ReturnVisit(ServerLevel level, Listener boss) {
        resident = boss.getUUID();
        day = level.getDayTime();
        tick = level.getGameTime();
        System.out.println("PORT SAVE " + resident + " local=" + day + " tick=" + tick);
    }

    /** 等区块和场地登记都已恢复后核对同一个守卫，允许读档边界有两刻误差 */
    Listener restored(ServerLevel level, ServerPlayer player) {
        waited = waited + 1;
        if (waited > LOAD_LIMIT) {
            throw new IllegalStateException("读档后找不到同一位原生报务员 " + resident);
        }
        if (level.getEntity(player.getUUID()) != player || !(level.getEntity(resident) instanceof Listener boss)) {
            return null;
        }
        if (!boss.binding().official()) {
            return null;
        }
        long passed = level.getGameTime() - tick;
        long daylight = level.getDayTime() - day;
        if (passed < 0 || Math.abs(daylight - passed * 2) > TOLERANCE) {
            throw new IllegalStateException("重新进入后时间不连续 " + passed + " " + daylight);
        }
        StationWalls.check(level, ArenaSite.at(level, boss.blockPosition()));
        System.out.println("PORT REOPEN OK " + boss.getUUID() + " localDelta=" + daylight + " gameDelta=" + passed);
        return boss;
    }
}
