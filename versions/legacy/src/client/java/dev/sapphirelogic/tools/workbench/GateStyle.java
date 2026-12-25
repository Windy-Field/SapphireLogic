package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.tools.logic.GatePlan;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** 逻辑门的电路符号、拉杆和连线，所有图标均可以用资源包替换 */
final class GateStyle {
    private static final ResourceLocation UP = BenchStyle.texture("switch_on");
    private static final ResourceLocation DOWN = BenchStyle.texture("switch_off");
    private static final ResourceLocation LIT = BenchStyle.texture("lamp_on");
    private static final ResourceLocation DARK = BenchStyle.texture("lamp_off");
    static final int SWITCH_HEIGHT = 20;
    static final int INPUT_LEFT = 3;
    static final int OUTPUT_LEFT = 86;
    static final int CENTER = BenchStyle.PAD_HEIGHT / 2;
    static final int UPPER = CENTER - 18;
    static final int LOWER = CENTER + 18;
    private static final int SYMBOL_SIZE = 40;
    private static final int SYMBOL_LEFT = (BenchStyle.PAD_WIDTH - SYMBOL_SIZE) / 2;
    private static final int PIN_OFFSET = 9;
    private static final int INPUT_LABEL = 31;
    private static final int OFF = 0xFF385994;
    private static final int ON = 0xFF146CE5;
    private static final int GLOW = 0xFF7BC8FF;

    /** 开关和走线共用端口坐标，让单输入和双输入电路都在面板中间对齐 */
    static void drawCircuit(GuiGraphics graphics, Font font, GatePlan plan,
                            int left, int top, boolean[] switches) {
        if (plan.logic.inputCount() == 1) {
            inputTrace(graphics, left, top, CENTER, CENTER, switches[0]);
            pin(graphics, font, "A", switches[0], left + 26, top + CENTER - 14);
        } else {
            inputTrace(graphics, left, top, UPPER, CENTER - PIN_OFFSET, switches[0]);
            inputTrace(graphics, left, top, LOWER, CENTER + PIN_OFFSET, switches[1]);
            pin(graphics, font, "A", switches[0], left + INPUT_LABEL, top + UPPER - 12);
            pin(graphics, font, "B", switches[1], left + INPUT_LABEL, top + LOWER + 3);
        }

        // 先画导线，再覆盖符号和指示灯，避免导线穿过取反圆圈
        boolean result = switches[2];
        int middle = top + CENTER;
        int output = left + SYMBOL_LEFT + SYMBOL_SIZE;
        trace(graphics, output - 2, middle, left + OUTPUT_LEFT + 6, middle, result);
        ResourceLocation symbol = BenchStyle.texture(plan.result);
        BenchStyle.sprite(graphics, symbol, left + SYMBOL_LEFT, middle - SYMBOL_SIZE / 2, SYMBOL_SIZE, SYMBOL_SIZE);
        pin(graphics, font, "Y", result, left + 80, middle - 19);
        ResourceLocation lamp = DARK;
        if (result) {
            lamp = LIT;
        }
        BenchStyle.sprite(graphics, lamp, left + 74, middle - 6, 12, 12);
    }

    /** 标出端口名称和当前数值，避免只能通过颜色判断 */
    private static void pin(GuiGraphics graphics, Font font, String name, boolean value, int x, int y) {
        Component label = Component.literal(name + " ").append(bit(value));
        BenchStyle.label(graphics, font, label, x, y, 16, BenchStyle.NOTE);
    }

    /** 拉杆位置和数值都能表示开关状态 */
    static void drawSwitch(GuiGraphics graphics, int x, int y, boolean active, boolean highlight) {
        ResourceLocation lever = DOWN;
        if (active) {
            lever = UP;
        }
        BenchStyle.sprite(graphics, lever, x + 1, y + 1, 18, 18);
        if (highlight) {
            graphics.renderOutline(x, y, 19, SWITCH_HEIGHT, BenchStyle.NOTE);
        }
    }

    /** 把布尔运算的结果交给游戏字体显示 */
    static Component bit(boolean active) {
        if (active) {
            return Component.literal("1");
        }
        return Component.literal("0");
    }

    /** 直角走线，开关附近留出足够的数字空间 */
    private static void inputTrace(GuiGraphics graphics, int left, int top, int start,
                                   int end, boolean powered) {
        int turn = left + 27;
        trace(graphics, left + 16, top + start, turn, top + start, powered);
        trace(graphics, turn, top + Math.min(start, end), turn, top + Math.max(start, end), powered);
        trace(graphics, turn, top + end, left + SYMBOL_LEFT + 2, top + end, powered);
    }

    /** 每段线用暗色外缘和一条亮芯表示接通状态 */
    private static void trace(GuiGraphics graphics, int left, int top, int right, int bottom, boolean powered) {
        int color = OFF;
        if (powered) {
            color = ON;
        }
        graphics.fill(left - 1, top - 1, right + 2, bottom + 2, color);
        if (powered) {
            graphics.fill(left, top, right + 1, bottom + 1, GLOW);
        }
    }
}
