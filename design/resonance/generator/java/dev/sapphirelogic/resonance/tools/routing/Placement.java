package dev.sapphirelogic.resonance.tools.routing;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 在分层机架上排布已有的门与存储单元。只在生成建筑时运行 */
final class Placement {
    private static final int ROUNDS = 285;
    private static final int PASSES = 30;
    private static final double START = 32;
    private static final double COOLING = 0.983;
    private static final double REGIONAL_WEIGHT = 0.20;
    private static final int NEARBY_DISTANCE = 19;
    private static final int GLOBAL_INTERVAL = 5;
    private final Layout layout;
    private final List<Slot> slots = new ArrayList<>();
    private final List<Layout.Line> affected = new ArrayList<>();
    private final Random random;
    private int revision;

    /** 布局使用固定种子，重复生成同一版建筑时不会改变线路 */
    Placement(Layout layout, int seed) {
        this.layout = layout;
        this.random = new Random(seed);
        for (int point : layout.seats) {
            slots.add(new Slot(point));
        }
    }

    /** 各组先放在自己的区域，再逐步缩短与相邻运算级之间的接线 */
    void arrange() {
        for (Layout.Device device : layout.devices) {
            Slot best = null;
            int distance = Integer.MAX_VALUE;
            for (Slot slot : slots) {
                if (slot.device == null) {
                    int cost = Grid.spacing(device.anchor, slot.pos);
                    if (cost < distance) {
                        best = slot;
                        distance = cost;
                    }
                }
            }
            if (best == null) {
                throw new IllegalStateException("机架位置不足");
            }
            best.place(device, random.nextInt(4));
        }
        buildNeighbors();
        double heat = START;
        for (int round = 0; round < ROUNDS; round = round + 1) {
            int attempts = slots.size() * PASSES;
            for (int turn = 0; turn < attempts; turn = turn + 1) {
                Slot first = pick();
                if (first.device == null) {
                    continue;
                }
                Slot second = pick();
                // 前期允许跨区移动，后期每五次只留一次远距离交换
                if (round > ROUNDS / 5 && turn % GLOBAL_INTERVAL != 0 && !first.nearby.isEmpty()) {
                    int index = random.nextInt(first.nearby.size());
                    second = first.nearby.get(index);
                }
                if (turn % 4 == 0 || first == second) {
                    rotate(first, heat);
                } else {
                    exchange(first, second, heat);
                }
            }
            heat = heat * COOLING;
        }
    }

    /** 同一座机架的间距固定，预先找好每个位置附近的座位供后续交换 */
    private void buildNeighbors() {
        for (Slot slot : slots) {
            for (Slot other : slots) {
                if (slot != other && Grid.spacing(slot.pos, other.pos) <= NEARBY_DISTANCE) {
                    slot.nearby.add(other);
                }
            }
        }
    }

    /** 从机架上挑选一个位置，包括当前空位 */
    private Slot pick() {
        return slots.get(random.nextInt(slots.size()));
    }

    /** 初期允许暂时拉长几根线，后期逐渐只接受更短的接法 */
    private boolean accept(double change, double heat) {
        if (change <= 0) {
            return true;
        }
        double probability = Math.exp(-change / heat);
        return random.nextDouble() < probability;
    }

    /** 转向后只重算连接到这只门的线路 */
    private void rotate(Slot slot, double heat) {
        begin(slot);
        int previous = slot.direction;
        double old = length();
        slot.place(slot.device, random.nextInt(4));
        if (!accept(length() - old, heat)) {
            slot.place(slot.device, previous);
        }
    }

    /** 对调两个座位。若连接代价没有改善，就按原来的朝向复原 */
    private void exchange(Slot first, Slot second, double heat) {
        begin(first);
        include(second);
        double old = length() + separation(first) + separation(second);
        Layout.Device original = first.device;
        int direction = first.direction;
        first.place(second.device, second.direction);
        second.place(original, direction);
        double updated = length() + separation(first) + separation(second);
        if (!accept(updated - old, heat)) {
            second.place(first.device, first.direction);
            first.place(original, direction);
        }
    }

    /** 区域中心只用于引导放置，不阻止必要的跨区接线 */
    private double separation(Slot slot) {
        if (slot.device == null) {
            return 0;
        }
        return REGIONAL_WEIGHT * Grid.spacing(slot.pos, slot.device.anchor);
    }

    /** 每次试放单独记号，同一条总线只比较一次 */
    private void begin(Slot first) {
        revision = revision + 1;
        affected.clear();
        include(first);
    }

    /** 收集输入和输出端接触的线网 */
    private void include(Slot slot) {
        if (slot.device == null) {
            return;
        }
        for (Layout.Pin pin : slot.device.pins) {
            Layout.Line line = pin.line;
            if (line != null && line.mark != revision) {
                line.mark = revision;
                affected.add(line);
            }
        }
    }

    /** 整条线用包围盒的长宽高估价，优先让同一功能区的引脚靠近 */
    private double length() {
        double total = 0;
        for (int index = 0; index < affected.size(); index = index + 1) {
            total = total + affected.get(index).cost();
        }
        return total;
    }

    /** 每个座位只能放一个器件，转向时输入和输出触点一起转动 */
    private static final class Slot {
        private final int pos;
        private final List<Slot> nearby = new ArrayList<>();
        private Layout.Device device;
        private int direction;

        /** 座位坐标在布线期间保持不动 */
        Slot(int pos) {
            this.pos = pos;
        }

        /** 记下当前器件的朝向，所有引脚以这个方位为准 */
        void place(Layout.Device next, int facing) {
            device = next;
            direction = facing;
            if (device != null) {
                device.position = pos;
                device.facing = facing;
                for (Layout.Pin pin : device.pins) {
                    int side = (pin.side + facing) % 4;
                    pin.position = pos + Grid.SIDES[side];
                }
            }
        }
    }
}
