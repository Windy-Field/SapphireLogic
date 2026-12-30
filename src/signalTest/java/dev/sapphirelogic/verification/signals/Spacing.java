package dev.sapphirelogic.verification.signals;

/** 在两级非门之间换用不同长度的粉线，区分门本身和中间线的影响 */
final class Spacing extends Scenario {
    private final int gap;

    /** 零格表示直接相连，最多放五格粉线 */
    Spacing(int gap) {
        super("gap_" + gap, 64);
        this.gap = gap;
    }

    /** 输入端、两只门和输出测点共线 */
    void build(Circuit board) {
        board.control("sapphire_lever", -2, 0);
        board.wire(-1, 0);
        board.gate("not", 0, 0);
        for (int step = 1; step <= gap; step = step + 1) {
            board.wire(step, 0);
        }
        board.gate("not", gap + 1, 0);
        board.wire(gap + 2, 0);
        board.watch("source", -2, 0);
        board.watch("first", 0, 0);
        board.watch("second", gap + 1, 0);
        board.watch("output", gap + 2, 0);
    }

    /** 先发三次一刻脉冲，再发两刻脉冲，捕捉第一门恢复和第二门采样的预约顺序 */
    void change(Circuit board, int tick) {
        int phase = tick % 16;
        boolean high = phase == 2 || tick == 51;
        board.drive(-2, 0, high);
        if (phase == 3) {
            board.compare("upstream_downstream", tick, board.at(0, 0), board.at(gap + 1, 0));
        }
    }
}
