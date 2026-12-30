package dev.sapphirelogic.tools.handbook;

import java.util.function.IntConsumer;

/** 一处可点击的书签或按钮，绘制与命中检查共用同一组坐标 */
final class BookButton {
    final int x;
    final int y;
    final int width;
    final int height;
    final String label;
    final IntConsumer action;
    final int value;
    BookIcon icon;
    Mark mark;
    boolean selected;
    boolean enabled = true;

    /** 控制符号直接按像素绘制，不随语言和字体偏移 */
    enum Mark {
        CLOSE, PREVIOUS, NEXT
    }

    /** 每个按钮都绑定具名方法和一个明确的目标值 */
    BookButton(int x, int y, int width, int height, String label, IntConsumer action, int value) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.label = label;
        this.action = action;
        this.value = value;
    }

    /** 在书页坐标中判断鼠标是否位于按钮内 */
    boolean contains(double horizontal, double vertical) {
        boolean insideWidth = horizontal >= x && horizontal < x + width;
        boolean insideHeight = vertical >= y && vertical < y + height;
        return enabled && insideWidth && insideHeight;
    }

    /** 页码和开关值都从这个按钮创建时的目标读取 */
    void press() {
        if (enabled) {
            action.accept(value);
        }
    }
}
