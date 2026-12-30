package dev.sapphirelogic.verification.signals;

/** 两个同类门交叉反馈。分别检查正常保持和禁态解除后的重新写入 */
final class Latch extends Scenario {
    private final boolean forbidden;
    private final boolean activeLow;
    private final String kind;

    /** 禁态没有规定的胜出方，单独记录，不能混入正常保持错误 */
    Latch(boolean forbidden) {
        this(forbidden, false);
    }

    /** 与非门低电平有效，用相反的电平重复同一组控制动作 */
    Latch(boolean forbidden, boolean activeLow) {
        super(label(forbidden, activeLow), 56);
        this.forbidden = forbidden;
        this.activeLow = activeLow;
        if (activeLow) {
            kind = "nand";
        } else {
            kind = "nor";
        }
    }

    /** 标出合法与禁态两个独立场景 */
    private static String label(boolean simultaneous, boolean activeLow) {
        String name = "latch";
        if (activeLow) {
            name = "nand_latch";
        }
        if (simultaneous) {
            name = name + "_invalid";
        }
        return name;
    }

    /** 一路朝前输出，另一路朝后输出，初始保持复位 */
    void build(Circuit board) {
        board.control("sapphire_lever", 0, -4);
        board.control("sapphire_lever", 4, 4);
        board.wire(0, -3);
        board.wire(4, 3);
        board.gate(kind, 0, -2);
        board.gate(kind, 4, 2, board.front.getOpposite());
        for (int step = 1; step <= 4; step = step + 1) {
            board.wire(step, -2);
            board.wire(4 - step, 2);
        }
        for (int lane = -1; lane <= 1; lane = lane + 1) {
            board.wire(0, lane);
            board.wire(4, lane);
        }
        board.drive(0, -4, !activeLow);
        board.drive(4, 4, activeLow);
        board.watch("reset", 0, -3);
        board.watch("set", 4, 3);
        board.watch("q", 0, -2);
        board.watch("other", 4, 2);
    }

    /** 先用四刻脉冲写入并保持，再分别试一刻短脉冲或禁态释放 */
    void change(Circuit board, int tick) {
        boolean reset = tick < 2 || tick >= 15 && tick < 19;
        boolean set = tick >= 4 && tick < 8;
        if (forbidden) {
            if (tick >= 24 && tick < 30) {
                reset = true;
                set = true;
            }
            // 禁态解除后先观察十刻，再验证一个新的有效脉冲可以恢复
            if (tick >= 42 && tick < 46) {
                set = true;
            }
        } else {
            if (tick == 24 || tick >= 44 && tick < 48) {
                set = true;
            }
            if (tick == 34) {
                reset = true;
            }
        }
        board.drive(0, -4, reset != activeLow);
        board.drive(4, 4, set != activeLow);
    }
}
