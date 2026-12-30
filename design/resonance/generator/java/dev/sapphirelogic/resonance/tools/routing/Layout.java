package dev.sapphirelogic.resonance.tools.routing;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 从门脚清单读取布线约束，固定灯屏与按键位置，把可移动器件交给排布器 */
final class Layout {
    static final int BLOCKED = -1;
    final List<Device> devices = new ArrayList<>();
    final List<Line> lines = new ArrayList<>();
    final List<Integer> seats = new ArrayList<>();
    final int[] allowed = new int[Grid.SIZE];
    private final Map<String, Line> signals = new HashMap<>();

    /** 允许布线的机架与预留操作间使用相同的局部坐标 */
    Layout(Path input) throws IOException {
        Arrays.fill(allowed, BLOCKED);
        for (String row : Files.readAllLines(input)) {
            String[] fields = row.split(" ");
            String command = fields[0];
            if (command.equals("area")) {
                area(fields);
            } else if (command.equals("seat")) {
                seats.add(point(fields, 1));
            } else if (command.equals("line")) {
                Line line = new Line(lines.size() + 1, fields[1]);
                signals.put(line.name, line);
                lines.add(line);
            } else if (command.equals("track")) {
                Line owner = signals.get(fields[1]);
                Pin pin = new Pin(owner, 0);
                pin.position = point(fields, 2);
                owner.pins.add(pin);
                allowed[pin.position] = owner.id;
            } else if (command.equals("device")) {
                device(fields);
            } else {
                throw new IOException("未知接线记录 " + row);
            }
        }
    }

    /** 写回器件位置和每条实际走线，灯位仍以原清单为准 */
    void write(Path output) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(output)) {
            for (Device device : devices) {
                String coordinates = Grid.coordinates(device.position);
                writer.write("device " + device.name + " " + coordinates + " " + Grid.DIRECTIONS[device.facing]);
                writer.newLine();
            }
            for (Line line : lines) {
                for (int point : line.path) {
                    writer.write("wire " + line.name + " " + Grid.coordinates(point));
                    writer.newLine();
                }
            }
        }
    }

    /** 机身占用自己和底面，四个方向只有对应的信号可以进入 */
    void reserve() {
        for (Device device : devices) {
            int point = device.position;
            allowed[point] = BLOCKED;
            allowed[point + Grid.UP] = BLOCKED;
            allowed[point - Grid.UP] = BLOCKED;
            for (int side : Grid.SIDES) {
                allowed[point + side] = BLOCKED;
            }
            for (Pin pin : device.pins) {
                if (pin.line != null) {
                    allowed[pin.position] = pin.line.id;
                }
            }
        }
        for (Line line : lines) {
            for (Pin pin : line.pins) {
                for (int offset : Grid.MARGIN) {
                    int point = pin.position + offset;
                    if (allowed[point] == 0) {
                        allowed[point] = line.id;
                    } else if (allowed[point] != line.id) {
                        allowed[point] = BLOCKED;
                    }
                }
            }
        }
        for (Line line : lines) {
            for (Pin pin : line.pins) {
                if (allowed[pin.position] != line.id) {
                    throw new IllegalArgumentException("触点冲突 " + line.name + " " + Grid.coordinates(pin.position));
                }
            }
        }
    }

    /** 一行指定一块长方体区域，后面的禁区可以在机架中挖出走道 */
    private void area(String[] fields) {
        int first = point(fields, 1);
        int last = point(fields, 4);
        int value = Integer.parseInt(fields[7]);
        for (int y = Grid.height(first); y <= Grid.height(last); y = y + 1) {
            for (int z = Grid.south(first); z <= Grid.south(last); z = z + 1) {
                int start = Grid.point(Grid.east(first), y, z);
                int end = Grid.point(Grid.east(last), y, z);
                Arrays.fill(allowed, start, end + 1, value);
            }
        }
    }

    /** 将各接口登记在信号上，存储单元的顺序是输出、数据、时钟、复位 */
    private void device(String[] fields) {
        Device device = new Device(fields[1], point(fields, 3));
        devices.add(device);
        connect(device, fields[1], 0);
        if (fields[2].equals("memory")) {
            connect(device, fields[6], 2);
            connect(device, fields[7], 3);
            connect(device, fields[8], 1);
        } else if (fields[2].equals("not")) {
            connect(device, fields[6], 2);
        } else {
            connect(device, fields[6], 3);
            connect(device, fields[7], 1);
        }
    }

    /** 空输入保持低电平，不允许旁边的线路绕进来 */
    private void connect(Device device, String signal, int side) {
        Line line = signals.get(signal);
        if (line == null && !signal.equals("-")) {
            throw new IllegalArgumentException("未登记信号 " + signal);
        }
        Pin pin = new Pin(line, side);
        device.pins.add(pin);
        if (line != null) {
            if (side == 0) {
                line.pins.add(0, pin);
            } else {
                line.pins.add(pin);
            }
        }
    }

    /** 按标准的东西、高度、南北顺序读坐标 */
    private int point(String[] fields, int from) {
        int east = Integer.parseInt(fields[from]);
        int height = Integer.parseInt(fields[from + 1]);
        int south = Integer.parseInt(fields[from + 2]);
        return Grid.point(east, height, south);
    }

    /** 一个器件的目标区域和实际位置 */
    static final class Device {
        final String name;
        final int anchor;
        final List<Pin> pins = new ArrayList<>();
        int position;
        int facing;

        /** 引脚随器件一起移动，区域中心不会变化 */
        Device(String name, int anchor) {
            this.name = name;
            this.anchor = anchor;
        }
    }

    /** 每个触点用相对于输出方向的角度编号 */
    static final class Pin {
        final Line line;
        final int side;
        int position;

        /** 朝向为零时，正面朝北，右侧朝东 */
        Pin(Line line, int side) {
            this.line = line;
            this.side = side;
        }
    }

    /** 一根蓝晶线可以从一个门接向许多输入和灯 */
    static final class Line {
        final int id;
        final String name;
        final List<Pin> pins = new ArrayList<>();
        final List<Integer> path = new ArrayList<>();
        int mark;

        /** 数字编号供网格快速比较，名字留给施工图与错误报告 */
        Line(int id, String name) {
            this.id = id;
            this.name = name;
        }

        /** 求所有端点所在包围盒的长宽高，避免为每次交换都重新寻路 */
        double cost() {
            int lowX = Grid.WIDTH;
            int lowY = Grid.LEVELS;
            int lowZ = Grid.WIDTH;
            int highX = -Grid.WIDTH;
            int highY = -Grid.LEVELS;
            int highZ = -Grid.WIDTH;
            for (int index = 0; index < pins.size(); index = index + 1) {
                int point = pins.get(index).position;
                int x = Grid.east(point);
                int y = Grid.height(point);
                int z = Grid.south(point);
                lowX = Math.min(lowX, x);
                lowY = Math.min(lowY, y);
                lowZ = Math.min(lowZ, z);
                highX = Math.max(highX, x);
                highY = Math.max(highY, y);
                highZ = Math.max(highZ, z);
            }
            int span = highX - lowX + highZ - lowZ;
            return span + (highY - lowY) * 1.75;
        }
    }
}
