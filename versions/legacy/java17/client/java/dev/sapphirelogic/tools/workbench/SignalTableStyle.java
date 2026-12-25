package dev.sapphirelogic.tools.workbench;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/** 真值表在原有电路面板内绘制，所有文字都使用玩家的游戏字体 */
final class SignalTableStyle {
    static final int ROWS_PER_PAGE = 4;
    private static final int MARGIN = 9;
    private static final int WIDTH = BenchStyle.PAD_WIDTH - 2 * MARGIN;
    private static final int HEADER = 5;
    private static final int FIRST_ROW = 19;
    private static final int ROW_HEIGHT = 12;
    private static final int STRIPE = 0xFF1C393E;
    private static final int RULE = 0xFF41616A;
    private static final int COLUMN = 0xFF93DFFF;
    private static final int HIGH = 0xFFFFDA85;
    private static final int LOW = 0xFFB6CAD1;

    /** 每页最多四行，非门只占两行，在面板内上下居中 */
    static void draw(GuiGraphics graphics, Font font, SignalTable table, int page, int left, int top) {
        int first = page * ROWS_PER_PAGE;
        int count = Math.min(ROWS_PER_PAGE, table.rowCount() - first);
        int start = top + (ROWS_PER_PAGE - count) * ROW_HEIGHT / 2;
        int x = left + MARGIN;
        int columnWidth = WIDTH / table.columns.size();
        for (int column = 0; column < table.columns.size(); column = column + 1) {
            String name = table.columns.get(column);
            Component label = columnName(name);
            int center = x + column * columnWidth + columnWidth / 2;
            BenchStyle.label(graphics, font, label, center, start + HEADER, columnWidth - 2, COLUMN);
        }
        graphics.fill(x, start + 15, x + WIDTH, start + 16, RULE);
        for (int row = 0; row < count; row = row + 1) {
            int y = start + FIRST_ROW + row * ROW_HEIGHT;
            if (row % 2 == 0) {
                graphics.fill(x, y - 2, x + WIDTH, y + ROW_HEIGHT - 2, STRIPE);
            }
            drawRow(graphics, font, table.row(first + row), x, y, columnWidth);
        }
    }

    /** 数字和引脚名直接显示，红石和蓝晶使用翻译 */
    private static Component columnName(String name) {
        if (name.equals("redstone") || name.equals("sapphire")) {
            return Component.translatable("sapphirelogic.bench.column." + name);
        }
        return Component.literal(name);
    }

    /** 逐列显示数值，用暖色突出接通的信号 */
    private static void drawRow(GuiGraphics graphics, Font font, List<String> values,
                                int x, int y, int columnWidth) {
        for (int column = 0; column < values.size(); column = column + 1) {
            String value = values.get(column);
            int color = BenchStyle.NOTE;
            if (value.equals("1")) {
                color = HIGH;
            } else if (value.equals("0")) {
                color = LOW;
            }
            int center = x + column * columnWidth + columnWidth / 2;
            BenchStyle.label(graphics, font, Component.literal(value), center, y, columnWidth - 2, color);
        }
    }
}
