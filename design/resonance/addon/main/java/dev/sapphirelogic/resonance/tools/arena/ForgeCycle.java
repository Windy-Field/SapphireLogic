package dev.sapphirelogic.resonance.tools.arena;

import com.mojang.serialization.Codec;
import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** 同一场战斗按三座机柜轮换。新版供电时长由地下电路决定，旧图纸才保存截止时刻 */
public final class ForgeCycle {
    private static final int LEGACY_TICKS = 200;
    public static final int PANEL_COUNT = 3;
    private static final int ALL = (1 << PANEL_COUNT) - 1;
    static final Codec<ForgeCycle> CODEC = RecordCodecBuilder.create(ForgeCycle::fields);
    private int spent;
    private int last;
    private long until;
    private long lastPress = Long.MIN_VALUE;

    /** 三个机柜从左到右各占一位，开局三个都能选择 */
    public ForgeCycle() {
        this(0, 0, 0);
    }

    /** 存档只记已用的机柜、上一个机柜和截止时刻 */
    private ForgeCycle(int spent, int last, long until) {
        this.spent = spent;
        this.last = last;
        this.until = until;
    }

    /** 新一轮不能连续使用上一轮最后一个机柜 */
    public boolean available(int index) {
        if (index < 0 || index >= PANEL_COUNT) {
            return false;
        }
        int bit = 1 << index;
        return (spent & bit) == 0 && bit != last;
    }

    /** 接线通过检查才计入轮换。同一刻的两名玩家最多选中一个机柜 */
    public boolean start(int index, long now) {
        if (!available(index) || lastPress == now) {
            return false;
        }
        last = 1 << index;
        spent = spent | last;
        if (spent == ALL) {
            spent = 0;
        }
        lastPress = now;
        return true;
    }

    /** 只为没有实体计时板的旧存档保留原有的十秒复位 */
    public void startLegacyTimer(long now) {
        until = now + LEGACY_TICKS;
    }

    /** 断电不清除轮换记录，橙钮只负责停止当前供电 */
    public void stop() {
        until = 0;
    }

    /** 旧档没有时限，或者世界时间被回拨时，都不能沿用永久高电平 */
    public boolean legacyPowered(long now) {
        return until > now && until - now <= LEGACY_TICKS;
    }

    /** 到时立即复位。若线路区块尚未加载，之后每秒再试一次 */
    public boolean due(long now, int retry) {
        return now == until || Math.floorMod(now - until, retry) == 0;
    }

    /** 新版不加入服务端的计时队列 */
    public boolean legacyPending() {
        return until > 0;
    }

    /** 存档校验只接受三个机柜的掩码 */
    private static App<RecordCodecBuilder.Mu<ForgeCycle>, ForgeCycle> fields(
            RecordCodecBuilder.Instance<ForgeCycle> fields) {
        var used = Codec.intRange(0, ALL).fieldOf("used").forGetter(ForgeCycle::spent);
        var previous = Codec.intRange(0, ALL).fieldOf("last").forGetter(ForgeCycle::last);
        var end = Codec.LONG.fieldOf("until").forGetter(ForgeCycle::until);
        return fields.group(used, previous, end).apply(fields, ForgeCycle::new);
    }

    /** 供存档读取本轮已用的三个位 */
    private int spent() {
        return spent;
    }

    /** 供存档读取上次选中的机柜 */
    private int last() {
        return last;
    }

    /** 记录世界总游戏刻，与昼夜时间无关 */
    private long until() {
        return until;
    }
}
