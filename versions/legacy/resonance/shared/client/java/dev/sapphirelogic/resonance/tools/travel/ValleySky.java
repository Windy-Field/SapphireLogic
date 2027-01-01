package dev.sapphirelogic.resonance.tools.travel;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.GameRules;

/** 两次时间同步包之间也要按本地昼夜速度移动太阳，避免每秒跳一次 */
public final class ValleySky implements ClientModInitializer {
    /** 远程联机和单机共用原版的时间包 */
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_WORLD_TICK.register(ValleySky::advance);
    }

    /** 客户端本身已推进一刻，只需补上差额 */
    private static void advance(ClientLevel level) {
        if (level.dimension() != Passage.VALLEY || !level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            return;
        }
        if (level.tickRateManager().runsNormally()) {
            level.setDayTime(level.getDayTime() + ValleyClock.RATE - 1);
        }
    }
}
