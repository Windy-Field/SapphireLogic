package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.ValleyClock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

/** 在专用测试存档中检查主世界、谐振界和游戏逻辑时钟各自的速度 */
final class DayCheck implements Runnable {
    private static final int SAMPLE_TICKS = 20;
    private final ServerLevel valley;
    private final ServerLevel overworld;
    private final boolean original;
    private int elapsed;
    private long day;
    private long sun;
    private long time;

    /** 记住测试世界原有的昼夜开关，采样后恢复 */
    DayCheck(ServerLevel level) {
        valley = level;
        overworld = level.getServer().overworld();
        original = level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
    }

    /** 开启昼夜采样一秒，再暂停一秒，游戏计时两次都应正常前进 */
    @Override
    public void run() {
        if (elapsed == 0) {
            sample(true);
        } else if (elapsed == SAMPLE_TICKS) {
            check(SAMPLE_TICKS);
            sample(false);
        } else if (elapsed == 2 * SAMPLE_TICKS) {
            check(0);
            change(original);
            System.out.println("PORT CLOCK rate=" + ValleyClock.RATE + " pause=ok");
        }
        elapsed = elapsed + 1;
    }

    /** 同一游戏刻从两个维度分别取样 */
    private void sample(boolean running) {
        change(running);
        day = valley.getDayTime();
        sun = overworld.getDayTime();
        time = valley.getGameTime();
    }

    /** 调整原版昼夜规则，不直接调用模组的时间推进逻辑 */
    private void change(boolean value) {
        var setting = valley.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        setting.set(value, valley.getServer());
    }

    /** 加速只影响谐振界日月，主世界和机器计时保持原速 */
    private void check(int expected) {
        long local = valley.getDayTime() - day;
        long remote = overworld.getDayTime() - sun;
        long logic = valley.getGameTime() - time;
        if (local != expected * ValleyClock.RATE || remote != expected || logic != SAMPLE_TICKS) {
            throw new IllegalStateException("时钟不同步，谐振界 " + local + "，主世界 " + remote + "，游戏刻 " + logic);
        }
    }
}
