package dev.sapphirelogic.resonance.tools.engineering;

/** 逐刻核对一个方波，只有相邻两次上升沿之间的整段波形正确才计数 */
public final class PulseCounter {
    private boolean previousHigh = true;
    private int position;
    private int cycles;
    private long previousTick = -1;

    /** 玩家更换材料或区块重新加载后，先等一次从灭到亮的变化 */
    public void reset() {
        previousHigh = true;
        position = 0;
        cycles = 0;
        previousTick = -1;
    }

    /** 当前输入与配方匹配时累积周期，错误的上升沿仍可作为下一次的起点 */
    public void sample(long tick, boolean high, ProcessTable.Step step) {
        // 玩家离开后区块可能停了很久，不能把前后两段波形接在一起
        if (tick != previousTick + 1) {
            reset();
        }
        previousTick = tick;
        boolean rising = high && !previousHigh;
        previousHigh = high;
        if (rising) {
            if (position == step.ticks()) {
                cycles = cycles + 1;
            } else {
                cycles = 0;
            }
            position = 1;
            return;
        }
        if (position == 0) {
            return;
        }
        // 该亮时必须亮，该灭时必须灭，周期结束后下一刻必须重新亮起
        boolean expectedHigh = position < step.highTicks();
        if (high != expectedHigh || position >= step.ticks()) {
            position = 0;
            cycles = 0;
            return;
        }
        position = position + 1;
    }

    /** 返回当前连续匹配的完整周期数 */
    public int cycles() {
        return cycles;
    }
}
