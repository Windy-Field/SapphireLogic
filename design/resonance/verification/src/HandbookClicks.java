package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.handbook.HandbookScreen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/** 从书页上的实际按钮开始操作，用下一帧的正文和步骤数核对结果 */
final class HandbookClicks {
    private static final int ROW = 19;
    private static final int FIRST = 63;
    private final List<Press> presses = new ArrayList<>();
    private final HandbookTrial trial;
    private int index;
    private String before;

    /** 每一项都记录目标、切换后的总步数，以及正文是否应当改变 */
    private static final class Press {
        private final int x;
        private final int y;
        private final int steps;
        private final boolean change;

        /** 保存一次点击的屏幕坐标、预期步数和正文是否变化 */
        private Press(int x, int y, int steps, boolean change) {
            this.x = x;
            this.y = y;
            this.steps = steps;
            this.change = change;
        }
    }

    /** 从断线开局，再用左栏图标、文字、按钮边缘和物品索引跳转 */
    HandbookClicks(HandbookTrial trial, boolean expanded) {
        this.trial = trial;
        presses.add(new Press(222, 224, 4, true));
        presses.add(new Press(390, 224, 4, true));
        presses.add(new Press(410, 14, 4, true));
        presses.add(new Press(306, 14, 4, false));
        presses.add(new Press(356, 14, 4, true));
        presses.add(new Press(250, 14, 4, true));
        presses.add(new Press(306, 14, 4, false));
        presses.add(new Press(431, 297, 3, true));
        presses.add(new Press(194, 297, 4, true));

        // 点图标进入第二章，点文字选下一条，再从按钮右边缘进入时钟一章
        presses.add(new Press(24, FIRST + ROW, 4, true));
        presses.add(new Press(81, FIRST + ROW, 4, true));
        presses.add(new Press(34, 42, 4, false));
        presses.add(new Press(148, FIRST + 3 * ROW, 8, true));
        presses.add(new Press(24, FIRST + ROW, 3, true));
        presses.add(new Press(181, 224, 3, false));
        presses.add(new Press(123, 42, 3, false));

        // 依次拍下物品索引里的每一行，最后一页再向后翻应当回到第一张
        int sheets = 3;
        if (expanded) {
            sheets = 6;
        }
        for (int sheet = 0; sheet < sheets; sheet = sheet + 1) {
            presses.add(new Press(136, 297, 3, false));
        }
        presses.add(new Press(26, 297, 3, false));
        presses.add(new Press(136, 297, 3, false));
        presses.add(new Press(14, FIRST, 4, true));
        presses.add(new Press(136, 297, 4, false));
        presses.add(new Press(63, FIRST + 3 * ROW, 7, true));

        // 为每一章的条目留一张截图，用于检查高矮不同的图标
        int chapters = 6;
        if (expanded) {
            chapters = 12;
        }
        for (int row = 0; row < chapters; row = row + 1) {
            presses.add(new Press(34, 42, 0, false));
            presses.add(new Press(24, FIRST + row * ROW, 0, true));
        }
        if (expanded) {
            // 最后一章的骑士页，点选三座机柜和复位键，再从分区图跳到冲锋演示
            presses.add(new Press(40, FIRST + 8 * ROW, 7, true));
            presses.add(new Press(311, 224, 7, true));
            for (int x : new int[]{193, 252, 311, 370}) {
                presses.add(new Press(x, 224, 7, false));
            }
            presses.add(new Press(428, 224, 7, true));
        }
        presses.add(new Press(34, 42, 0, false));
    }

    /** 读完前一次点击的结果再点下一个按钮，截图保存的是这次操作前的画面 */
    int next(HandbookScreen screen) {
        String text = screen.getNarrationMessage().getString();
        if (index > 0) {
            Press last = presses.get(index - 1);
            if (last.steps > 0 && screen.stepCount() != last.steps) {
                throw new IllegalStateException("手册没有跳到指定页 " + last);
            }
            if (last.change && text.equals(before)) {
                throw new IllegalStateException("手册点击后正文没有变化 " + last);
            }
        }
        if (index == presses.size()) {
            System.out.println("HANDBOOK CLICKS count=" + index + " button=left");
            return 0;
        }
        Press press = presses.get(index);
        MouseButtonEvent event = trial.pointer(screen, press.x, press.y);
        if (!event.isLeftMouse() || !screen.mouseClicked(event, false)) {
            throw new IllegalStateException("手册没有接收鼠标左键 " + press);
        }
        before = text;
        index = index + 1;
        return 8000 + index;
    }
}
