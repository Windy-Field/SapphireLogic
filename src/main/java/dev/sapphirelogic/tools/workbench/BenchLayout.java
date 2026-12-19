package dev.sapphirelogic.tools.workbench;

/** 服务端创建槽位和客户端绘制背景共用的坐标，原点是面板左上角 */
public final class BenchLayout {
    public static final int WIDTH = 212;
    public static final int HEIGHT = 212;
    public static final int INPUT_X = 19;
    public static final int INPUT_TOP = 46;
    public static final int INPUT_SPACING = 23;
    public static final int RESULT_X = 175;
    public static final int RESULT_Y = 49;
    public static final int INVENTORY_X = 26;
    public static final int INVENTORY_Y = 130;

    /** 少于三个原料槽时也保持整组居中 */
    public static int inputY(int index, int total) {
        int unused = WorkbenchPlan.MAX_INPUTS - total;
        return INPUT_TOP + unused * INPUT_SPACING / 2 + index * INPUT_SPACING;
    }
}
