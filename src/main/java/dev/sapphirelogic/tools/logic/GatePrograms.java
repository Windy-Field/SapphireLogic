package dev.sapphirelogic.tools.logic;

import java.util.Arrays;
import java.util.List;

/** 装配台用三个拉杆的位置选门，非门有单独的按钮 */
public final class GatePrograms {
    public static final int DEFAULT = 0;
    public static final int INVERTER = 8;
    private static final int RESERVED_PAIR = 6;

    /** 从左到右读 A、B、Y，三个位置的权重分别是 4、2、1 */
    public static int encode(boolean first, boolean second, boolean invert) {
        int code = 0;
        if (first) {
            code = 4;
        }
        if (second) {
            code = code + 2;
        }
        if (invert) {
            code = code + 1;
        }
        return code;
    }

    /** 将服务器同步的编号还原成三个拉杆的状态 */
    public static boolean[] positions(int code) {
        boolean first = code >= 4;
        boolean second = code % 4 >= 2;
        boolean invert = code % 2 == 1;
        return new boolean[]{first, second, invert};
    }

    /** 每次只改变被点击的那一位，其他两位保持原状 */
    public static int toggle(int code, int index) {
        boolean[] switches = positions(code);
        switches[index] = !switches[index];
        return encode(switches[0], switches[1], switches[2]);
    }

    /** 按配方各自声明的编码排好顺序 */
    public static List<GatePlan> load() {
        GatePlan[] plans = new GatePlan[INVERTER + 1];
        for (GatePlan plan : GateModule.plans()) {
            int index = plan.selection;
            if (plans[index] != null) {
                throw new IllegalArgumentException(plan.result + " 与 " + plans[index].result + " 的选门编码重复");
            }
            plans[index] = plan;
        }

        // 110 和 111 尚未分配给新门时，沿用与门和与非门
        for (int index = 0; index < plans.length; index = index + 1) {
            if (index >= RESERVED_PAIR && index < INVERTER && plans[index] == null) {
                plans[index] = plans[index - RESERVED_PAIR];
            }
            if (plans[index] == null) {
                throw new IllegalArgumentException("装配台缺少编号为 " + index + " 的门");
            }
        }
        List<GatePlan> ordered = Arrays.asList(plans);
        return List.copyOf(ordered);
    }
}
