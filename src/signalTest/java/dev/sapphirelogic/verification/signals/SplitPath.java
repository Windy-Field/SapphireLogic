package dev.sapphirelogic.verification.signals;

/** 两个等深的反相支路接到异或门，两路一致时输出应一直为零 */
final class SplitPath extends Scenario {
    private final int firstSide;

    /** 交换两条支路的摆放先后，电路和信号源保持一样 */
    SplitPath(int firstSide) {
        super("split_" + firstSide, PulseTrain.LAST);
        this.firstSide = firstSide;
    }

    /** 两只非门同时读取一根粉线，输出彼此独立 */
    void build(Circuit board) {
        board.control("sapphire_lever", -4, 0);
        board.wire(-3, 0);
        for (int side : new int[]{firstSide, -firstSide}) {
            board.wire(-3, side);
            board.wire(-3, 2 * side);
            board.gate("not", -2, 2 * side);
            board.wire(-1, 2 * side);
            board.wire(0, 2 * side);
            board.wire(0, side);
        }
        board.gate("xor", 0, 0);
        board.wire(1, 0);
        board.watch("source", -3, 0);
        board.watch("left", 0, -1);
        board.watch("right", 0, 1);
        board.watch("gate", 0, 0);
        board.watch("output", 1, 0);
    }

    /** 与直线实验共用输入，特别检查相邻两次翻转是否造成假脉冲 */
    void change(Circuit board, int tick) {
        board.drive(-4, 0, PulseTrain.high(tick));
        if (tick == 3 || tick == 133) {
            board.compare("left_xor", tick, board.at(-2, -2), board.center);
            board.compare("right_xor", tick, board.at(-2, 2), board.center);
        }
    }
}
