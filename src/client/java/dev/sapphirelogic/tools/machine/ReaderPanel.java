package dev.sapphirelogic.tools.machine;

import dev.sapphirelogic.content.machine.ReaderMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;

/** 让机壳、纸带和玩家背包共用原版的亮边与暗边样式 */
public final class ReaderPanel {
    public static final int WIDTH = 208;
    public static final int HEIGHT = 195;
    public static final int FIRST_HOLE = 46;
    public static final int HOLE_TOP = 37;
    public static final int PITCH = 18;
    public static final int INK = 0xFF383531;
    public static final int BLUE = 0xFF14528C;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF474747;
    private static final int DARK = 0xFF202633;
    private static final int CASE = 0xFFC6C6C6;
    private static final int PAPER = 0xFFF9E5BB;
    private static final int BRASS = 0xFFB36C36;
    private static final int LIGHT = 0xFF78ECFF;

    /** 先画底板，再按菜单中槽位的真实位置补上凹槽 */
    public static void panel(GuiGraphicsExtractor graphics, ReaderMenu menu, int x, int y) {
        rectangle(graphics, x, y, WIDTH, HEIGHT, 0xFF131313);
        rectangle(graphics, x + 1, y + 1, WIDTH - 2, HEIGHT - 2, WHITE);
        rectangle(graphics, x + 3, y + 3, WIDTH - 4, HEIGHT - 4, 0xFF555555);
        rectangle(graphics, x + 3, y + 3, WIDTH - 6, HEIGHT - 6, CASE);
        rectangle(graphics, x + 7, y + 24, 194, 45, SHADOW);
        rectangle(graphics, x + 8, y + 25, 193, 44, WHITE);
        rectangle(graphics, x + 8, y + 25, 192, 43, DARK);
        rectangle(graphics, x + 41, y + 35, 152, 24, 0xFFE0BC87);
        rectangle(graphics, x + 42, y + 36, 150, 22, PAPER);
        roller(graphics, x + 39, y + 32);
        roller(graphics, x + 191, y + 32);
        for (Slot slot : menu.slots) {
            socket(graphics, x + slot.x, y + slot.y);
        }
        int head = x + FIRST_HOLE + PITCH * menu.head();
        if (menu.ready()) {
            rectangle(graphics, head, y + 30, 16, 3, BLUE);
            rectangle(graphics, head + 2, y + 30, 12, 2, LIGHT);
            rectangle(graphics, head, y + 60, 16, 3, BLUE);
            rectangle(graphics, head + 2, y + 61, 12, 2, LIGHT);
        }
    }

    /** 在打孔处显示 1 或 0，同时用深浅区分是否打通 */
    public static void hole(GuiGraphicsExtractor graphics, Font font, int x, int y, boolean high, boolean hover) {
        int base = 0xFFE6CCA0;
        int ink = INK;
        String label = "0";
        if (high) {
            base = DARK;
            ink = LIGHT;
            label = "1";
        }
        if (hover) {
            rectangle(graphics, x - 1, y + 1, 18, 18, 0xFF2C9DD0);
        }
        rectangle(graphics, x, y + 2, 16, 16, base);
        int start = x + (16 - font.width(label)) / 2;
        graphics.text(font, label, start, y + 6, ink, false);
    }

    /** 两个滚筒夹持纸带边缘 */
    private static void roller(GuiGraphicsExtractor graphics, int x, int y) {
        rectangle(graphics, x, y, 5, 29, BRASS);
        rectangle(graphics, x + 1, y + 1, 2, 26, 0xFFFFCA6D);
    }

    /** 物品的有效区域固定为十六像素见方 */
    private static void socket(GuiGraphicsExtractor graphics, int x, int y) {
        rectangle(graphics, x - 1, y - 1, 18, 18, WHITE);
        rectangle(graphics, x - 1, y - 1, 17, 17, SHADOW);
        rectangle(graphics, x, y, 16, 16, 0xFF8B8B8B);
    }

    /** 把面板上的宽高换算成绘图接口接收的两个角 */
    private static void rectangle(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + height, color);
    }
}
