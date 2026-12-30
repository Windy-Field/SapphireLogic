package dev.sapphirelogic.verification.signals;

/** 一个受控或非门加四个非门构成环形时钟，验证反馈周期和停止行为 */
final class RingClock extends Scenario {
    /** 从停止状态启动四周，停止后再次启动 */
    RingClock() {
        super("ring", 80);
    }

    /** 四只非门直接首尾相接，末端由蓝晶粉送回或非门 */
    void build(Circuit board) {
        board.control("sapphire_lever", 0, -2);
        board.wire(0, -1);
        board.gate("nor", 0, 0);
        for (int gate = 1; gate <= 4; gate = gate + 1) {
            board.gate("not", gate, 0);
        }
        board.wire(5, 0);
        board.wire(5, 1);
        for (int step = 0; step <= 5; step = step + 1) {
            board.wire(step, 2);
        }
        board.wire(0, 1);
        board.drive(0, -2, true);
        board.watch("disable", 0, -1);
        board.watch("osc", 0, 0);
        board.watch("feedback", 0, 1);
    }

    /** 拉高禁用端时，时钟应当停止且不继续翻转 */
    void change(Circuit board, int tick) {
        boolean disabled = tick < 2 || tick >= 42 && tick < 54 || tick >= 70;
        board.drive(0, -2, disabled);
    }
}
