package dev.sapphirelogic.tools.viewer;

/** 以 18 像素为一个材料格，所有位置相对于配方内容区左上角 */
public final class ViewerLayout {
    public static final int GRID_SIZE = 3;
    public static final int WIDTH = 130;
    public static final int HEIGHT = 74;
    public static final int STEP = 18;
    public static final int GRID_LEFT = 6;
    public static final int GRID_TOP = 2;
    public static final int OUTPUT_X = 102;
    public static final int OUTPUT_Y = 20;
    public static final int ARROW_X = 69;
    public static final int ARROW_Y = 21;
    public static final int LABEL_Y = 61;
    public static final int TEXT_COLOR = 0xFF404040;
    public static final int LIGHT_TEXT = 0xFFF0F0F0;

    /** 左侧三列不随有序配方的空位移动 */
    public static int left(ViewerRecipe.Input input) {
        return GRID_LEFT + input.column * STEP;
    }

    /** 装配材料排一行，工作台材料保留各自行号 */
    public static int top(ViewerRecipe.Input input) {
        return GRID_TOP + input.row * STEP;
    }
}
