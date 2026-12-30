package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/** 每个游戏刻读取粉线本身的电平，换区时也不能把两组线路叠亮 */
final class ForgeMeter {
    static final int OFF = Integer.MIN_VALUE;
    private static final int CENTER_COUNT = 213;
    private static final int SIDE_COUNT = 166;
    private final ForgeFloor floor;
    private final FieldVisit visit;
    private final List<BlockPos> wires = new ArrayList<>();
    private int peak;

    /** 补好指定数量的断点后记录坐标，保留其他断点和原有盖板 */
    ForgeMeter(ForgeFloor floor, int repairs) {
        this.floor = floor;
        visit = floor.visit;
        for (int x = -27; x <= 27; x = x + 1) {
            for (int row = -27; row <= 28; row = row + 1) {
                BlockPos point = floor.at(x, 2, row);
                if (floor.wire(point)) {
                    wires.add(point);
                }
            }
        }
        visit.expect(wires.size() == ForgeFloor.WIRES + repairs, "修复后的粉线数量不对");
    }

    /** 逐刻监测亮线总量，包括旧线路熄灭、新线路接通的过渡 */
    void sample() {
        int count = powered();
        if (count > peak) {
            peak = count;
            System.out.println("FORGE PEAK " + peak + "/" + wires.size());
        }
        visit.expect(count * 2 <= wires.size(), "切换时通电超过半场 " + count);
    }

    /** 稳定后检查六盏灯和两排主线，计数包含机柜内部和中央的分支 */
    void verify(int active) {
        int expected = 0;
        if (active == 0) {
            expected = CENTER_COUNT;
        } else if (active != OFF) {
            expected = SIDE_COUNT;
        }
        int count = powered();
        visit.expect(count == expected, "通电数量错误 " + active + " 得到 " + count + " 预期 " + expected);
        if (active != OFF) {
            visit.expect(count * 4 >= wires.size(), "通电不足四分之一");
        }
        for (int column : ForgeFloor.LINES) {
            boolean far = active == column;
            boolean near = false;
            if (active == 0) {
                near = column != 0;
            } else if (active != OFF) {
                near = column == 0;
            }
            lamp(column, 1, ForgeFloor.FAR_LAMP, far);
            lamp(column, 2, ForgeFloor.LAMP, near);
            region(column, -1, far);
            region(column, 1, near);
        }
        System.out.println("FORGE ZONES input=" + active + " live=" + count + "/" + wires.size());
    }

    /** 柜顶的灯表示可用的按钮，供电结束后不会自动恢复已用的机会 */
    void ready(boolean left, boolean center, boolean right) {
        for (int column : ForgeFloor.LINES) {
            boolean expected = center;
            if (column < 0) {
                expected = left;
            } else if (column > 0) {
                expected = right;
            }
            lamp(floor.seat(column), 4, ForgeFloor.PANEL, expected);
        }
    }

    /** 按实际方块统计，绝缘盖板不改变电平 */
    private int powered() {
        int count = 0;
        for (BlockPos point : wires) {
            var state = visit.level.getBlockState(point);
            if (state.getValue(SapphireWireBlock.POWERED)) {
                count = count + 1;
            }
        }
        return count;
    }

    /** 检查靠机柜的地灯和入口灯是否响应 */
    private void lamp(int column, int height, int row, boolean expected) {
        BlockPos point = floor.at(column, height, row);
        var lamp = visit.level.getBlockState(point);
        visit.expect(lamp.getValue(BlockStateProperties.LIT) == expected, "指示灯状态错误 " + point);
    }

    /** 中央九排用于分配信号，外侧各区的回纹或菱形都应当整段亮灭 */
    private void region(int column, int direction, boolean expected) {
        for (int offset = -6; offset <= 6; offset = offset + 1) {
            for (int row = 5; row <= 19; row = row + 1) {
                BlockPos point = floor.at(column + offset, 2, direction * row);
                if (floor.wire(point)) {
                    var state = visit.level.getBlockState(point);
                    boolean active = state.getValue(SapphireWireBlock.POWERED);
                    visit.expect(active == expected, "区域内出现错误电平 " + point);
                }
            }
        }
    }
}
