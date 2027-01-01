package dev.sapphirelogic.resonance.tools.routing;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** 多层机架的施工工具。每次只重排互相碰到的线网，游戏运行时不会装入这个类 */
public final class BoardRouter {
    private static final int MAX_ROUNDS = 168;
    private static final int SMALL_BATCH = 5;
    private static final int RELIEF_INTERVAL = 8;
    private static final int INITIAL_COST = 32;
    private static final int INCREASE = 6;
    private static final int HISTORY = 36;
    static final int STEP = 10;
    static final int CLIMB = 18;
    static final int BEND = 15;
    private final Layout layout;
    private final int[] neighbors = new int[Grid.SIZE];
    private final int[] history = new int[Grid.SIZE];
    private final int[] included = new int[Grid.SIZE];
    private final int[] ceiling = new int[Grid.SIZE];
    private final int[] visited = new int[Grid.SIZE];
    private final int[] best = new int[Grid.SIZE];
    private final int[] previous = new int[Grid.SIZE];
    private final PriorityQueue<Step> queue = new PriorityQueue<>();
    private Crossings crossings;
    private int revision;
    private int branch;
    private int collision = INITIAL_COST;

    /** 网格数据只在这一张机架上复用 */
    private BoardRouter(Layout layout) {
        this.layout = layout;
    }

    /** 读取建造清单，输出所有实际器件和每一格蓝晶粉的位置 */
    public static void main(String[] args) throws IOException {
        Layout layout = new Layout(Path.of(args[0]));
        int seed = Integer.parseInt(args[2]);
        new Placement(layout, seed).arrange();
        layout.reserve();
        BoardRouter router = new BoardRouter(layout);
        router.route();
        router.shorten();
        layout.write(Path.of(args[1]));
    }

    /** 初次先铺短线，后面优先给长距离总线找出通路 */
    private void route() {
        List<Layout.Line> batch = new ArrayList<>(layout.lines);
        Comparator<Layout.Line> order = Comparator.comparingDouble(Layout.Line::cost);
        batch.sort(order);
        for (int round = 1; round <= MAX_ROUNDS; round = round + 1) {
            for (Layout.Line line : batch) {
                mark(line, -1);
                line.path.clear();
                if (!connect(line)) {
                    throw new IllegalStateException("无法接入 " + line.name);
                }
                mark(line, 1);
            }
            batch.clear();
            int length = 0;
            int conflicts = 0;
            for (Layout.Line line : layout.lines) {
                length = length + line.path.size();
                int mistakes = conflicts(line);
                if (mistakes > 0) {
                    batch.add(line);
                    conflicts = conflicts + mistakes;
                }
            }
            System.out.println("Copper pass " + round + " nets=" + batch.size()
                    + " conflicts=" + conflicts + " length=" + length);
            if (batch.isEmpty()) {
                return;
            }
            if (batch.size() < SMALL_BATCH && round % RELIEF_INTERVAL == 0) {
                release(batch);
            }
            batch.sort(order.reversed());
            collision = collision + INCREASE;
        }
        for (Layout.Line line : batch) {
            System.out.println("仍有冲突 " + line.name);
        }
        throw new IllegalStateException("线路没有完全分开");
    }

    /** 接通全部器件后再逐条尝试缩短，失败时完整保留原走线 */
    private void shorten() {
        crossings = new Crossings(layout);
        Arrays.fill(history, 0);
        List<Layout.Line> lines = new ArrayList<>(layout.lines);
        Comparator<Layout.Line> order = Comparator.comparingDouble(Layout.Line::cost);
        lines.sort(order.reversed());
        int saved = 0;
        for (Layout.Line line : lines) {
            if (crossings.fixed(line)) {
                continue;
            }
            crossings.remove(line);
            mark(line, -1);
            List<Integer> original = new ArrayList<>(line.path);
            line.path.clear();
            if (!connect(line) || !crossings.improves(original, line.path)) {
                line.path.clear();
                line.path.addAll(original);
            }
            saved = saved + original.size() - line.path.size();
            mark(line, 1);
            crossings.commit(line);
        }
        System.out.println("Plate pass saved=" + saved + " crossings=" + crossings.count());
    }

    /** 残余冲突持续多轮时，允许紧贴冲突处的邻线一起短距离绕行 */
    private void release(List<Layout.Line> batch) {
        revision = revision + 1;
        for (Layout.Line line : batch) {
            mark(line, -1);
            for (int point : line.path) {
                if (neighbors[point] > 0) {
                    for (int first : Grid.MARGIN) {
                        for (int second : Grid.MARGIN) {
                            included[point + first + second] = revision;
                        }
                    }
                }
            }
            mark(line, 1);
        }
        for (Layout.Line line : layout.lines) {
            for (int point : line.path) {
                if (included[point] == revision) {
                    if (!batch.contains(line)) {
                        batch.add(line);
                    }
                    break;
                }
            }
        }
        for (Layout.Line line : batch) {
            mark(line, -1);
            line.path.clear();
        }
    }

    /** 临时扣除自己的占用量之后，剩下的都是其他线的冲突 */
    private int conflicts(Layout.Line line) {
        mark(line, -1);
        int total = 0;
        revision = revision + 1;
        for (int point : line.path) {
            included[point] = revision;
        }
        for (int point : line.path) {
            boolean overlap = included[point + Grid.UP] == revision || included[point + 2 * Grid.UP] == revision;
            if (neighbors[point] > 0 || overlap) {
                history[point] = history[point] + HISTORY;
                total = total + 1;
            }
        }
        mark(line, 1);
        return total;
    }

    /** 一格可能同时靠近几根线，因此分别加减每一段的占用量 */
    private void mark(Layout.Line line, int change) {
        for (int point : line.path) {
            for (int offset : Grid.MARGIN) {
                int at = point + offset;
                neighbors[at] = neighbors[at] + change;
            }
        }
    }

    /** 从输出端长出一棵连通的树，每次让最近的未接端子回到这棵树上 */
    private boolean connect(Layout.Line line) {
        revision = revision + 1;
        // 所有尚未接入的触点也需要预留下方支撑与上方空间
        for (Layout.Pin pin : line.pins) {
            int pos = pin.position;
            ceiling[pos - Grid.UP] = revision;
            ceiling[pos + Grid.UP] = revision;
            ceiling[pos - 2 * Grid.UP] = revision;
            ceiling[pos + 2 * Grid.UP] = revision;
        }
        List<Layout.Pin> remaining = new ArrayList<>(line.pins);
        include(line, remaining.removeFirst().position);
        while (!remaining.isEmpty()) {
            int bestDistance = Integer.MAX_VALUE;
            int chosen = 0;
            int target = 0;
            for (int index = 0; index < remaining.size(); index = index + 1) {
                int start = remaining.get(index).position;
                for (int point : line.path) {
                    int distance = Grid.spacing(start, point);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        target = point;
                        chosen = index;
                    }
                }
            }
            int start = remaining.remove(chosen).position;
            if (included[start] != revision && !trace(line, start, target)) {
                return false;
            }
        }
        return true;
    }

    /** 已接入的格子可以继续分支，正上方和正下方要给支撑块留位置 */
    private void include(Layout.Line line, int point) {
        included[point] = revision;
        ceiling[point - 2 * Grid.UP] = revision;
        ceiling[point + 2 * Grid.UP] = revision;
        ceiling[point - Grid.UP] = revision;
        ceiling[point + Grid.UP] = revision;
        line.path.add(point);
    }

    /** 在允许爬一级台阶的十二种走法中寻找铺线代价较低的路线 */
    private boolean trace(Layout.Line line, int start, int goal) {
        branch = branch + 1;
        queue.clear();
        queue.add(new Step(start, 0, 0, 0));
        best[start] = 0;
        visited[start] = branch;
        while (!queue.isEmpty()) {
            Step step = queue.remove();
            int point = step.position;
            if (step.cost != best[point]) {
                continue;
            }
            if (included[point] == revision) {
                while (point != start) {
                    int parent = previous[point];
                    int move = parent - point;
                    if (Math.abs(move) == 4 || Math.abs(move) == 4 * Grid.WIDTH) {
                        // 一步跨过的三格也是实际粉线，要按顺序补回完整的引线
                        int side = move / 4;
                        for (int stepIndex = 1; stepIndex < 4; stepIndex = stepIndex + 1) {
                            include(line, point + side * stepIndex);
                        }
                    }
                    point = parent;
                    include(line, point);
                }
                return true;
            }
            for (int side : Grid.SIDES) {
                if (side == -step.side) {
                    continue;
                }
                for (int rise : Grid.STEP) {
                    int next = point + side + rise;
                    int allowed = layout.allowed[next];
                    if (allowed != 0 && allowed != line.id) {
                        continue;
                    }
                    if (ceiling[next] == revision) {
                        continue;
                    }
                    int cost = step.cost + STEP + history[next];
                    if (step.side != side && step.side != 0) {
                        cost = cost + BEND;
                    }
                    if (rise != 0) {
                        cost = cost + CLIMB;
                    }
                    if (neighbors[next] != 0) {
                        if (crossings == null) {
                            cost = cost + collision;
                        } else {
                            if (rise != 0 || !crossings.fits(point, side, neighbors, ceiling, revision)) {
                                continue;
                            }
                            next = point + 4 * side;
                            cost = cost + STEP * 3 + Crossings.PLATE;
                        }
                    }
                    if (visited[next] == branch && cost >= best[next]) {
                        continue;
                    }
                    visited[next] = branch;
                    best[next] = cost;
                    previous[next] = point;
                    int estimate = cost + remainingCost(next, goal);
                    queue.add(new Step(next, side, cost, estimate));
                }
            }
        }
        return false;
    }

    /** 斜坡同时走过一格水平距离和一格竖直距离 */
    private int remainingCost(int point, int goal) {
        int dx = Math.abs(Grid.east(point) - Grid.east(goal));
        int dz = Math.abs(Grid.south(point) - Grid.south(goal));
        int rise = Math.abs(Grid.height(point) - Grid.height(goal));
        return 14 * Math.max(dx + dz, rise) + CLIMB * rise;
    }

    /** 相同代价下优先选择离目标更近的一步，最后按坐标消除顺序差异 */
    private static final class Step implements Comparable<Step> {
        private final int position;
        private final int side;
        private final int cost;
        private final int estimate;

        /** 给候选格保存进入方向、已经付出的代价和预计总长度 */
        private Step(int position, int side, int cost, int estimate) {
            this.position = position;
            this.side = side;
            this.cost = cost;
            this.estimate = estimate;
        }

        /** 比较待检查的格子，优先取出预计总长度最短的一格 */
        @Override
        public int compareTo(Step other) {
            int order = Integer.compare(estimate, other.estimate);
            if (order == 0) {
                order = Integer.compare(other.cost, cost);
            }
            if (order == 0) {
                order = Integer.compare(position, other.position);
            }
            return order;
        }
    }
}
