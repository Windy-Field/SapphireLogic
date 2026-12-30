package dev.sapphirelogic.resonance.tools.routing;

import java.util.List;

/** 在已接通的线路上查找可用盖板替代的绕行，只有更短或更平整时才更换 */
final class Crossings {
    private static final int MIN_LENGTH = 9;
    static final int PLATE = 12;
    private final int[] occupied = new int[Grid.SIZE];
    private final int[] marked = new int[Grid.SIZE];
    private final boolean[] locked;
    private final Layout layout;
    private int check;
    private int count;

    /** 记录当前平面上每一格属于哪条线 */
    Crossings(Layout layout) {
        this.layout = layout;
        locked = new boolean[layout.lines.size() + 1];
        for (Layout.Line line : layout.lines) {
            commit(line);
        }
    }

    /** 一旦上下两根线接好就不再拆开其中一根 */
    boolean fixed(Layout.Line line) {
        return locked[line.id] || line.path.size() < MIN_LENGTH;
    }

    /** 只在试走一条新线路时撤下旧线 */
    void remove(Layout.Line line) {
        for (int point : line.path) {
            occupied[point] = 0;
        }
    }

    /** 重新登记完整路线，邻近的支线不允许占用第三个端口 */
    void commit(Layout.Line line) {
        for (int point : line.path) {
            if (occupied[point] != 0) {
                locked[occupied[point]] = true;
                locked[line.id] = true;
                count = count + 1;
            }
            occupied[point] = line.id;
        }
    }

    /** 返回实际使用的盖板数 */
    int count() {
        return count;
    }

    /** 跨接前后各留两个平链接头，禁止跨过门脚、按钮、转角和分叉 */
    boolean fits(int start, int side, int[] neighbors, int[] ceiling, int revision) {
        int center = start + side * 2;
        int owner = occupied[center];
        if (owner == 0 || neighbors[center] != 3) {
            return false;
        }
        int normal = 1;
        if (Math.abs(side) == 1) {
            normal = Grid.WIDTH;
        }
        if (occupied[center + normal] != owner || occupied[center - normal] != owner) {
            return false;
        }
        if (neighbors[center - side] != 1 || neighbors[center + side] != 1 || neighbors[center + 2 * side] != 0) {
            return false;
        }
        for (int index = 1; index <= 4; index = index + 1) {
            int point = start + side * index;
            if (layout.allowed[point] != 0 || ceiling[point] == revision) {
                return false;
            }
        }
        return true;
    }

    /** 比较长度、实际转向和台阶，拒绝同一根线在一格里来回上坡 */
    boolean improves(List<Integer> before, List<Integer> after) {
        if (after.size() > before.size()) {
            return false;
        }
        int previous = cost(before);
        int replacement = cost(after);
        return replacement >= 0 && replacement < previous;
    }

    /** 沿实际连接逐格计算，斜坡只从较低的一端计一次 */
    private int cost(List<Integer> points) {
        check = check + 1;
        for (int point : points) {
            if (marked[point] == check) {
                return -1;
            }
            marked[point] = check;
        }
        int price = points.size() * BoardRouter.STEP;
        for (int point : points) {
            if (marked[point + Grid.UP] == check || marked[point + 2 * Grid.UP] == check) {
                return -1;
            }
            boolean alongX = false;
            boolean alongZ = false;
            for (int side : Grid.SIDES) {
                for (int rise : Grid.STEP) {
                    if (marked[point + side + rise] != check) {
                        continue;
                    }
                    if (rise > 0) {
                        price = price + BoardRouter.CLIMB;
                    }
                    if (Math.abs(side) == 1) {
                        alongX = true;
                    } else {
                        alongZ = true;
                    }
                }
            }
            if (occupied[point] != 0) {
                if (alongX && alongZ) {
                    return -1;
                }
                price = price + PLATE;
            }
            if (alongX && alongZ) {
                price = price + BoardRouter.BEND;
            }
        }
        return price;
    }
}
