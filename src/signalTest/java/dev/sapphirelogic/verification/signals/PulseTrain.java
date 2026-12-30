package dev.sapphirelogic.verification.signals;

/** 脉冲宽度按实际游戏刻给出，两个脉冲之间至少留出两级门和灯的恢复时间 */
final class PulseTrain {
    static final int LAST = 160;
    private static final int[] RISES = {2, 12, 22, 32, 42, 52, 62, 74, 88, 103};
    private static final int[] WIDTHS = {1, 2, 3, 4, 5, 6, 7, 8, 10, 20};

    /** 最后再送八个高一刻、低一刻的连续脉冲 */
    static boolean high(int tick) {
        for (int index = 0; index < WIDTHS.length; index = index + 1) {
            int age = tick - RISES[index];
            if (age >= 0 && age < WIDTHS[index]) {
                return true;
            }
        }
        return tick >= 132 && tick < 148 && tick % 2 == 0;
    }
}
