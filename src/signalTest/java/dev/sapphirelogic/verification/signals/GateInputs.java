package dev.sapphirelogic.verification.signals;

/** 遍历双输入门的全部输入跳变，正反两次交换拉杆的更新顺序 */
final class GateInputs extends Scenario {
    private static final int[] WORDS = {0, 0, 1, 0, 2, 0, 3, 1, 1, 2, 1, 3, 2, 2, 3, 3, 0};
    private final String kind;
    private final boolean reverse;

    /** 先让四种输入分别稳定四刻，再在每一刻切换，最后两刻回到零 */
    GateInputs(String kind, boolean reverse) {
        super(label(kind, reverse), 36);
        this.kind = kind;
        this.reverse = reverse;
    }

    /** 将左右两侧的驱动顺序写入场景名 */
    private static String label(String kind, boolean reverse) {
        if (reverse) {
            return "truth_" + kind + "_rl";
        }
        return "truth_" + kind + "_lr";
    }

    /** 两侧粉线长度相等，输出处也单独放置一格粉线 */
    void build(Circuit board) {
        for (int side : new int[]{-1, 1}) {
            board.control("sapphire_lever", 0, side * 3);
            board.wire(0, side * 2);
            board.wire(0, side);
        }
        board.gate(kind, 0, 0);
        board.wire(1, 0);
        board.watch("left", 0, -1);
        board.watch("right", 0, 1);
        board.watch("gate", 0, 0);
        board.watch("output", 1, 0);
    }

    /** 高位控制左输入，低位控制右输入 */
    void change(Circuit board, int tick) {
        int value = 0;
        if (tick < 16) {
            value = tick / 4;
        } else if (tick - 16 < WORDS.length) {
            value = WORDS[tick - 16];
        }
        boolean left = value >= 2;
        boolean right = value % 2 == 1;
        if (reverse) {
            board.drive(0, 3, right);
            board.drive(0, -3, left);
        } else {
            board.drive(0, -3, left);
            board.drive(0, 3, right);
        }
    }
}
