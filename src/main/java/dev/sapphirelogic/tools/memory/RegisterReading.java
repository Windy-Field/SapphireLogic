package dev.sapphirelogic.tools.memory;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.progress.CircuitProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** 把玩家面前的一排晶体从左向右读成二进制数，最右边是个位 */
final class RegisterReading {
    private static final int DISPLAY_BITS = 16;
    private static final String STATION_NUMBER = "1101";
    private static final String PREFIX = "sapphirelogic.memory.";
    private final int width;
    private final StringBuilder bits = new StringBuilder();
    private int position;
    private String data;
    private String clock;
    private String reset;

    /** 位数决定是否同时显示十进制数 */
    RegisterReading(int width) {
        this.width = width;
    }

    /** 每经过一个晶体就记下一位，选中位置从左边第一块开始数 */
    void append(boolean powered, boolean selected) {
        bits.append(digit(powered));
        if (selected) {
            position = bits.length();
        }
    }

    /** 数据取当前这一块，时钟和复位取整排两端的实际输入 */
    void inputs(ServerLevel level, BlockPos pos, Direction front, BlockPos first, BlockPos last) {
        data = input(level, pos, front.getOpposite());
        clock = input(level, first, front.getCounterClockWise());
        reset = input(level, last, front.getClockWise());
    }

    /** 只检查玩家主动读出的结果，自动运行的机器不会给附近的人发进度 */
    void checkProgress(Player player) {
        if (bits.charAt(position - 1) == '1' && data.equals("0")) {
            CircuitProgress.award(player, "hold_bit");
        }
        if (STATION_NUMBER.contentEquals(bits)) {
            CircuitProgress.award(player, "thirteen");
        }
    }

    /** 短排显示完整数值，长排只截取点击位置附近的位，避免文字超出屏幕 */
    Component message() {
        String output = bits.substring(position - 1, position);
        if (width == 1) {
            return Component.translatable(PREFIX + "cell", data, output, clock, reset);
        }
        String value = displayValue();
        return Component.translatable(PREFIX + "value", width, value, position, output, data, clock, reset);
    }

    /** 保留二进制开头的零，只有完整显示时才换算十进制 */
    String displayValue() {
        String value = window();
        if (width <= DISPLAY_BITS) {
            int number = Integer.parseInt(value, 2);
            value = value + " = " + number;
        }
        return value;
    }

    /** 选中第一位或最后一位时，把窗口靠到相应的一端 */
    private String window() {
        if (width <= DISPLAY_BITS) {
            return bits.toString();
        }
        int start = Math.max(0, position - 1 - DISPLAY_BITS / 2);
        start = Math.min(start, width - DISPLAY_BITS);
        int end = start + DISPLAY_BITS;
        String value = bits.substring(start, end);
        if (start > 0) {
            value = "…" + value;
        }
        if (end < width) {
            value = value + "…";
        }
        return value;
    }

    /** 未加载的触点显示问号，避免把未知信号显示成断电 */
    private String input(ServerLevel level, BlockPos pos, Direction side) {
        if (!SapphireSignal.loaded(level, pos.relative(side))) {
            return "?";
        }
        return digit(SapphireSignal.read(level, pos, side));
    }

    /** 统一用灯亮表示 1，灯灭表示 0 */
    private String digit(boolean powered) {
        if (powered) {
            return "1";
        }
        return "0";
    }
}
