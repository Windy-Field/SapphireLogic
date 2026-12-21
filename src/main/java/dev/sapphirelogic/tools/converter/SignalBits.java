package dev.sapphirelogic.tools.converter;

/** 蓝晶端口与原版红石强度之间的数值换算 */
public final class SignalBits {
    public static final int MAX = 15;
    public static final int PORTS = 4;
    private static final int[] WEIGHTS = {8, 1, 2, 4};

    /** 从正面开始顺时针数，依次为前、右、后、左 */
    public static int weight(int turns) {
        return WEIGHTS[turns];
    }

    /** 例如 13 除以 4 得到奇数 3，表示 4 这一位接通 */
    public static boolean active(int value, int weight) {
        return value / weight % 2 == 1;
    }
}
