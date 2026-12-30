package dev.sapphirelogic.tools.handbook;

import java.util.ArrayList;
import java.util.List;

/** 铜角封皮、目录和方格纸的尺寸与配色 */
final class BookStyle {
    static final int WIDTH = 476;
    static final int HEIGHT = 320;
    static final int LEFT = 13;
    static final int COLUMN = 136;
    static final int PAGE = 165;
    static final int CONTENT = 293;
    static final int PICTURE_TOP = 93;
    static final int PICTURE_HEIGHT = 104;
    static final int INK = 0xFF24343A;
    static final int COPPER = 0xFF8B4D26;
    static final int BLUE = 0xFF145777;
    static final int HOVER = 0xFF227D94;
    static final int PALE = 0xFFFFF1C9;
    static final int DARK = 0xFF102D3D;
    static final int EDGE = 0xFFD6B77D;
    static final int LINE = 0xFFCEBC91;
    static final int PAPER = 0xFFFFF4DC;
    static final int INNER = 0xFFF2E6C8;
    static final int AQUA = 0xFF92E1EA;
    private static final int DISABLED = 0xFF897B64;
    private static final int GRID = 0xFFCFDBD1;
    private static final int PLATE = 0xFFE5EDE3;
    private static final int GRID_SPACING = 10;
    private static final int LEADING = 10;

    /** 封面向下错开几像素，露出书边和铜扣 */
    static void binding(BookCanvas out) {
        out.rect(0, 1, WIDTH, HEIGHT - 1, DARK);
        out.rect(2, 2, WIDTH - 4, HEIGHT - 5, 0xFF497080);
        out.rect(3, 3, WIDTH - 6, HEIGHT - 7, 0xFF163C4E);
        out.rect(7, 28, WIDTH - 14, HEIGHT - 34, COPPER);
        out.rect(8, 28, WIDTH - 16, HEIGHT - 35, EDGE);
        out.rect(8, 27, WIDTH - 16, HEIGHT - 37, INNER);
        out.rect(155, 27, WIDTH - 163, HEIGHT - 37, PAPER);
        out.rect(150, 27, 2, HEIGHT - 37, LINE);
        out.rect(152, 27, 2, HEIGHT - 36, EDGE);
        out.rect(154, 27, 1, HEIGHT - 36, COPPER);
        out.rect(155, 27, 3, HEIGHT - 37, EDGE);
        out.rect(158, 27, 2, HEIGHT - 37, INNER);
        out.rect(PAGE, 282, CONTENT, 1, LINE);
        for (int x : new int[]{1, WIDTH - 9}) {
            for (int y : new int[]{1, HEIGHT - 9}) {
                out.rect(x, y, 8, 8, EDGE);
                out.rect(x + 2, y + 2, 4, 4, COPPER);
                out.rect(x + 3, y + 3, 2, 2, PALE);
            }
        }
    }

    /** 让模型、读数和下方控制区保持在各自区域中 */
    static void stage(BookCanvas out, Demo demo) {
        int top = PICTURE_TOP;
        int height = PICTURE_HEIGHT;
        out.rect(PAGE, top, CONTENT, height + 15, LINE);
        out.rect(PAGE + 1, top + 1, CONTENT - 2, height + 13, PLATE);
        for (int x = PAGE + 6; x < PAGE + CONTENT - 2; x = x + GRID_SPACING) {
            out.rect(x, top + 2, 1, height, GRID);
        }
        for (int y = top + 6; y < top + height; y = y + GRID_SPACING) {
            out.rect(PAGE + 2, y, CONTENT - 4, 1, GRID);
        }
        out.world(demo.scene, PAGE + 2, top + 2, CONTENT - 4, height - 1);
        out.center(demo.status, PAGE + 4, top + height + 3, CONTENT - 8, BLUE);
    }

    /** 在文稿原有的断行之间自动折行，英文优先在空格处换行 */
    static void paragraph(BookCanvas out, String body, int y, int height) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : body.split("\n")) {
            String rest = paragraph;
            while (out.font.width(rest) > CONTENT) {
                String first = out.font.plainSubstrByWidth(rest, CONTENT);
                int split = first.length();
                int space = first.lastIndexOf(' ');
                if (space > first.length() / 2 && first.charAt(split - 1) < 128) {
                    split = space;
                }
                lines.add(rest.substring(0, split));
                rest = rest.substring(split).stripLeading();
            }
            if (!rest.isBlank()) {
                lines.add(rest);
            }
        }
        int spacing = Math.min(LEADING + 1, height / Math.max(1, lines.size()));
        for (String line : lines) {
            out.text(line, PAGE, y, CONTENT, INK);
            y = y + spacing;
        }
    }

    /** 纸张上的蓝色选中条和深色封皮上的铜色按钮 */
    static void button(BookCanvas out, BookButton button, boolean hover) {
        int fill = INNER;
        int text = INK;
        int edge = LINE;
        if (!button.enabled) {
            text = DISABLED;
            fill = PAPER;
        } else if (button.selected || hover) {
            fill = BLUE;
            if (hover) {
                fill = HOVER;
            }
            text = PALE;
            edge = DARK;
        }
        int x = button.x;
        int y = button.y;
        int width = button.width;
        int height = button.height;
        out.rect(x, y, width, height, edge);
        out.rect(x + 1, y + 1, width - 2, height - 2, fill);
        if (button.mark != null) {
            symbol(out, button, text);
        } else if (button.icon == null) {
            out.center(button.label, x + 3, y + (height - 8) / 2, width - 6, text);
        } else {
            out.bookmark(button.icon, x + 11, y + height / 2);
            out.text(button.label, x + 23, y + (height - 8) / 2, width - 26, text);
        }
    }

    /** 叉号和箭头都从按钮中心向两边对称展开 */
    private static void symbol(BookCanvas out, BookButton button, int color) {
        int centerX = button.x + button.width / 2;
        int centerY = button.y + button.height / 2;
        if (button.mark == BookButton.Mark.CLOSE) {
            // 偶数高的按钮以中间两行之间的缝为中心
            for (int row = 0; row < 8; row = row + 1) {
                int inset = Math.min(row, 7 - row);
                int y = centerY - 4 + row;
                out.rect(centerX - 4 + inset, y, 2, 1, color);
                out.rect(centerX + 2 - inset, y, 2, 1, color);
            }
            return;
        }
        // 奇数高的按钮正中有一行，箭头尖端落在这一行
        for (int row = -4; row <= 4; row = row + 1) {
            int x = centerX - 3 + Math.abs(row);
            if (button.mark == BookButton.Mark.NEXT) {
                x = centerX + 1 - Math.abs(row);
            }
            out.rect(x, centerY + row, 2, 1, color);
        }
    }
}
