package dev.sapphirelogic.resonance.tools.routing;

/** 把三维坐标换算成数组下标，外侧两格留给邻接检查，实际可铺线区域由建筑清单指定 */
final class Grid {
    static final int WIDTH = 168;
    static final int CENTER = WIDTH / 2;
    static final int LEVELS = 40;
    static final int BASE = 35;
    static final int UP = WIDTH * WIDTH;
    static final int SIZE = UP * LEVELS;
    static final int[] SIDES = {-WIDTH, 1, WIDTH, -1};
    static final String[] DIRECTIONS = {"north", "east", "south", "west"};
    static final int[] STEP = {0, UP, -UP};
    static final int[] MARGIN = clearance();

    /** 以区块对齐的主板原点为零，负坐标也能落入数组 */
    static int point(int x, int y, int z) {
        if (Math.abs(x) > CENTER - 2 || Math.abs(z) > CENTER - 2 || y < 2 - BASE || y >= LEVELS - BASE - 2) {
            throw new IllegalArgumentException("接线坐标超出机架");
        }
        return x + CENTER + (z + CENTER) * WIDTH + (y + BASE) * UP;
    }

    /** 还原东西方向的坐标 */
    static int east(int pos) {
        return pos % WIDTH - CENTER;
    }

    /** 还原南北方向的坐标 */
    static int south(int pos) {
        return pos / WIDTH % WIDTH - CENTER;
    }

    /** 还原相对主板的高度 */
    static int height(int pos) {
        return pos / UP - BASE;
    }

    /** 输出坐标使用和方块模板相同的顺序 */
    static String coordinates(int pos) {
        return east(pos) + " " + height(pos) + " " + south(pos);
    }

    /** 元件排布时，高差越大越需要留出爬坡空间 */
    static int spacing(int first, int last) {
        int east = Math.abs(east(first) - east(last));
        int south = Math.abs(south(first) - south(last));
        int rise = Math.abs(height(first) - height(last));
        return east + south + rise * 2;
    }

    /** 水平方向还要检查上下各一格，防止粉线沿台阶接到旁边 */
    private static int[] clearance() {
        int[] result = new int[3 + SIDES.length * STEP.length];
        result[0] = 0;
        result[1] = UP;
        result[2] = -UP;
        int index = 3;
        for (int side : SIDES) {
            for (int rise : STEP) {
                result[index] = side + rise;
                index = index + 1;
            }
        }
        return result;
    }
}
