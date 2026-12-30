package dev.sapphirelogic.tools.signal;

/** 不启动游戏也能逐刻检查延时、存档和调档，实际方块接线另由信号测试覆盖 */
public final class DelayCheck {
    private static final String INPUT = "10110100011110111010101000000011010000001";

    /** 一次调节只能跨过一档，端点处也可以沿反方向退回来 */
    public static void run() {
        int current = DelayLine.MIN;
        for (int delay = DelayLine.MIN; delay <= DelayLine.MAX; delay = delay + 1) {
            require(current == delay, "调节跳过了档位");
            int next = DelayLine.adjust(current, false);
            require(DelayLine.adjust(next, true) == current, "正反调节不能恢复");
            checkStream(delay);
            checkSteady(delay, next, false);
            checkSteady(delay, next, true);
            current = next;
        }
        require(current == DelayLine.MIN, "最大档位无法回到起点");
    }

    /** 每一步都从上一步的存档恢复，再比较独立输入表中对应时刻的值 */
    private static void checkStream(int delay) {
        int saved = 0;
        for (int tick = 1; tick <= INPUT.length() + delay; tick = tick + 1) {
            DelayLine line = new DelayLine();
            line.restore(saved, delay);
            boolean output = line.advance(high(tick - 1), delay);
            require(output == high(tick - delay), "恢复后信号错误，档位 " + delay + " 第 " + tick + " 刻");
            saved = line.saved();
            if (tick == INPUT.length() + delay) {
                require(!line.hasPending(delay), "信号排空后仍需轮询");
            }
        }
    }

    /** 对已稳定的电源来回调档，不能产生额外的亮灭 */
    private static void checkSteady(int delay, int next, boolean high) {
        DelayLine line = new DelayLine();
        for (int tick = 0; tick < delay; tick = tick + 1) {
            line.advance(high, delay);
        }
        line.resize(delay, next, high);
        require(!line.hasPending(next), "调档产生了额外脉冲");
        require(line.advance(high, next) == high, "调档改变稳定输出");
        line.resize(next, delay, high);
        require(line.advance(high, delay) == high, "反向调档改变稳定输出");
    }

    /** 输入表前后都保持断电 */
    private static boolean high(int tick) {
        if (tick < 0 || tick >= INPUT.length()) {
            return false;
        }
        return INPUT.charAt(tick) == '1';
    }

    /** 把错误原因交给构建日志 */
    private static void require(boolean valid, String reason) {
        if (!valid) {
            throw new AssertionError(reason);
        }
    }
}
