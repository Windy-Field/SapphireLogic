package dev.sapphirelogic.verification.signals;

/** 两个独立电源共用粉线，检查其中一个断开是否误断整条线路 */
final class MultiSource extends Scenario {
    /** 撤回第一个电源后，第二个电源保持到第十二刻 */
    MultiSource() {
        super("sources", 36);
    }

    /** 在直线中间拉出支路接非门，检查输出能否同时恢复 */
    void build(Circuit board) {
        board.control("sapphire_lever", -5, 0);
        board.control("sapphire_lever", 5, 0);
        for (int step = -4; step <= 4; step = step + 1) {
            board.wire(step, 0);
        }
        board.wire(0, 1);
        board.gate("not", 0, 2, board.front.getClockWise());
        board.watch("source", -5, 0);
        board.watch("aux", 5, 0);
        board.watch("wire", 0, 0);
        board.watch("branch", 0, 1);
        board.watch("gate", 0, 2);
    }

    /** 先让两路错开数刻，再在同一刻先断后接 */
    void change(Circuit board, int tick) {
        boolean main = tick >= 2 && tick < 8;
        boolean auxiliary = tick >= 5 && tick < 12;
        if (tick >= 18 && tick < 24) {
            main = true;
        }
        if (tick >= 24 && tick < 30) {
            auxiliary = true;
        }
        board.drive(-5, 0, main);
        board.drive(5, 0, auxiliary);
    }
}
