package dev.sapphirelogic.resonance.tools.travel;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;

/** 谐振界每游戏刻走两个昼夜刻。机器、信号和战斗继续读取原版游戏刻 */
public final class ValleyClock extends SavedData implements ModInitializer {
    public static final int RATE = 2;
    private static final String FILE = "sapphirelogic_valley_time";
    private long day;

    /** 注册监听器即可，实际时钟由每个世界各自读档 */
    @Override
    public void onInitialize() {
        ServerWorldEvents.LOAD.register(ValleyClock::load);
        ServerTickEvents.END_WORLD_TICK.register(ValleyClock::advance);
    }

    /** 只有谐振界使用独立的存档，不会修改主世界、下界或其他模组的时间 */
    private static void load(MinecraftServer server, ServerLevel level) {
        if (level.dimension() != Passage.VALLEY) {
            return;
        }
        if (!(level.getLevelData() instanceof LocalTime settings)) {
            throw new IllegalStateException("谐振界无法绑定独立时钟");
        }
        var factory = new SavedData.Factory<>(ValleyClock::new, ValleyClock::restore, null);
        ValleyClock clock = level.getDataStorage().computeIfAbsent(factory, FILE);
        settings.sapphirelogicBind(clock);
    }

    /** 旧版的附属世界没有自己的时间推进逻辑，暂停昼夜时也要跟着暂停 */
    private static void advance(ServerLevel level) {
        if (level.dimension() != Passage.VALLEY || !level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            return;
        }
        if (level.tickRateManager().runsNormally()) {
            level.setDayTime(level.getDayTime() + RATE);
        }
    }

    /** 睡眠、月相和商人作息共用这一个值 */
    public long day() {
        return day;
    }

    /** 玩家睡醒和原版时间命令也通过同一个接口修改时钟 */
    public void set(long value) {
        day = value;
        setDirty();
    }

    /** 写入谐振界当前的昼夜刻 */
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("day", day);
        return tag;
    }

    /** 重新进服时从离开前的昼夜刻继续 */
    private static ValleyClock restore(CompoundTag tag, HolderLookup.Provider registries) {
        ValleyClock result = new ValleyClock();
        result.day = tag.getLong("day");
        return result;
    }
}
