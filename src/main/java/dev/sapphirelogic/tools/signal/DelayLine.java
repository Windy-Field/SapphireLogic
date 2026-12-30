package dev.sapphirelogic.tools.signal;

/** 每一位记录一个游戏刻的输入，最低位是刚读到的值 */
public final class DelayLine {
    public static final int MIN = 1;
    public static final int MAX = 20;
    private int samples;

    /** 正向和反向调节都能绕过端点，从默认的一刻可以直接调到二十刻 */
    public static int adjust(int delay, boolean decrease) {
        if (decrease) {
            if (delay == MIN) {
                return MAX;
            }
            return delay - 1;
        }
        if (delay == MAX) {
            return MIN;
        }
        return delay + 1;
    }

    /** 输入变化后下一刻才第一次采样，所以一刻档直接输出本次采样值 */
    public boolean advance(boolean high, int delay) {
        // 所有记录向输出端移动一格，刚腾出的最低位原本为零
        samples = (samples << 1) & mask(delay);
        if (high) {
            samples = samples | 1;
        }
        int oldest = 1 << (delay - 1);
        return (samples & oldest) != 0;
    }

    /** 整段全亮或全灭时，继续移位也不会改变输出，可以等下一次输入变化 */
    public boolean hasPending(int delay) {
        return samples != 0 && samples != mask(delay);
    }

    /** 调短时保留最近的输入，调长时用当前输出补齐新增的时间，常亮信号不会闪断 */
    public void resize(int oldDelay, int newDelay, boolean output) {
        if (newDelay > oldDelay && output) {
            int extra = mask(newDelay) ^ mask(oldDelay);
            samples = samples | extra;
        }
        samples = samples & mask(newDelay);
    }

    /** 一个整数就能随区块保存全部待输出的脉冲 */
    public int saved() {
        return samples;
    }

    /** 只恢复当前档位内的记录，忽略存档中多余的高位 */
    public void restore(int saved, int delay) {
        samples = saved & mask(delay);
    }

    /** 例如三刻档保留最低三位，二进制掩码为 111 */
    private int mask(int delay) {
        return (1 << delay) - 1;
    }
}
