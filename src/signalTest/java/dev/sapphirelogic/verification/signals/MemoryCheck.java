package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.memory.RegisterCheck;
import dev.sapphirelogic.tools.memory.RegisterLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/** 旋转电路并跨区块拼接，逐位验证四根平行粉线和时钟、复位之间的隔离 */
final class MemoryCheck {
    private static final int BITS = 4;
    private static final int LENGTH = 3;
    private static final int FIRST_WORD = 8;
    private static final int WORD_TICKS = 6;
    private static final int VALUES = 16;
    private static final int LAST_TEST = FIRST_WORD + WORD_TICKS * VALUES;
    private final List<Circuit> rows = new ArrayList<>();
    private final Circuit shift;
    private final Circuit separate;
    private int age;

    /** 每个朝向一排四位板，另外单独搭一排首尾直连的移位电路 */
    MemoryCheck(ServerLevel level) {
        int height = 104;
        for (Direction front : Direction.Plane.HORIZONTAL) {
            rows.add(new Circuit(level, new BlockPos(31, height, 31), front));
            height = height + 4;
        }
        shift = new Circuit(level, new BlockPos(-32, 110, -32), Direction.NORTH);
        separate = new Circuit(level, new BlockPos(0, 115, 0), Direction.NORTH);
    }

    /** 运行完毕只移走本试验的方块，原有信号实验随后继续 */
    boolean finished() {
        if (age > LAST_TEST + 50) {
            return true;
        }
        if (age == 0) {
            for (Circuit row : rows) {
                install(row);
            }
            RegisterCheck extra = new RegisterCheck(shift.level, GameBridge.block("memory_cell"),
                    GameBridge.block("sapphire_block"));
            extra.verify();
            installShift();
            installSeparate();
        }
        if (age >= FIRST_WORD && age < LAST_TEST) {
            for (Circuit row : rows) {
                writeWord(row, age - FIRST_WORD);
            }
            shiftBits(age - FIRST_WORD);
            checkSeparate(age - FIRST_WORD);
        }
        if (age >= LAST_TEST) {
            for (Circuit row : rows) {
                splitAndReset(row, age - LAST_TEST);
            }
        }
        if (age == LAST_TEST + 50) {
            for (Circuit row : rows) {
                row.clear();
            }
            shift.clear();
            separate.clear();
            System.out.println("LAB MEMORY OK directions=4 words=16 parallel=3 split reset shift");
        }
        age = age + 1;
        return false;
    }

    /** 交替使用先布线和先放板的顺序，第一位在区块边缘 */
    private void install(Circuit row) {
        boolean wiresFirst = row.front == Direction.NORTH || row.front == Direction.EAST;
        if (wiresFirst) {
            layWires(row);
        }
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            place(row, bit);
        }
        if (!wiresFirst) {
            layWires(row);
        }
        // 独立摆放时两侧插口必须都在
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            check(row, hasPin(row, bit, "CLK") && hasPin(row, bit, "RST"), "相邻时自动拼接");
        }
        for (int bit = 0; bit < BITS - 1; bit = bit + 1) {
            link(row, bit);
        }
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            check(row, hasPin(row, bit, "D") && hasPin(row, bit, "Q"), "数据插口丢失");
            check(row, hasPin(row, bit, "CLK") == (bit == 0), "时钟插口外露");
            check(row, hasPin(row, bit, "RST") == (bit == BITS - 1), "复位插口外露");
        }
        row.control("sapphire_lever", 0, -1);
        row.control("sapphire_lever", 0, BITS);
    }

    /** 连续三格长的平行线，整排中间没有空隙 */
    private void layWires(Circuit row) {
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            row.control("sapphire_lever", -LENGTH - 1, bit);
            for (int distance = 1; distance <= LENGTH; distance = distance + 1) {
                row.wire(-distance, bit);
                row.wire(distance, bit);
            }
        }
    }

    /** 用板子本身的输出属性核对掉电保持，再检查每一格粉线 */
    private void writeWord(Circuit row, int tick) {
        int value = tick / WORD_TICKS;
        int phase = tick % WORD_TICKS;
        if (phase == 0) {
            row.drive(0, -1, false);
            setData(row, value);
        }
        if (phase == 1) {
            checkWires(row, -1, value);
            row.drive(0, -1, true);
        }
        if (phase == 3) {
            checkOutput(row, value);
            setData(row, VALUES - 1 - value);
        }
        if (phase == 5) {
            checkOutput(row, value);
        }
    }

    /** 时钟和复位同时升高时清零，释放复位后要等新的上升沿 */
    private void splitAndReset(Circuit row, int tick) {
        if (tick == 0) {
            row.drive(0, -1, false);
            setData(row, 15);
        }
        if (tick == 3) {
            row.drive(0, -1, true);
            row.drive(0, BITS, true);
        }
        if (tick == 6) {
            checkOutput(row, 0);
            row.drive(0, BITS, false);
        }
        if (tick == 10) {
            checkOutput(row, 0);
            row.drive(0, -1, false);
            link(row, 1);
        }
        if (tick == 14) {
            check(row, hasPin(row, 1, "RST") && hasPin(row, 2, "CLK"), "拆开后没有恢复插口");
            row.drive(0, -1, true);
        }
        if (tick == 18) {
            checkOutput(row, 3);
            link(row, 1);
        }
        if (tick == 22) {
            checkOutput(row, 3);
            row.drive(0, -1, false);
            setData(row, 10);
        }
        if (tick == 25) {
            row.drive(0, -1, true);
        }
        if (tick == 29) {
            checkOutput(row, 10);
            // 保持时钟为高时再复位，确认异步清零
            row.drive(0, BITS, true);
        }
        if (tick == 33) {
            checkOutput(row, 0);
            row.put(row.at(0, 1), Blocks.AIR.defaultBlockState());
        }
        if (tick == 37) {
            check(row, hasPin(row, 0, "RST") && hasPin(row, 2, "CLK"), "拆除中间位后接缝未释放");
            place(row, 1);
        }
        if (tick == 42) {
            check(row, hasPin(row, 1, "CLK") && hasPin(row, 1, "RST"), "补回的新板继承旧接缝");
        }
    }

    /** 两块板保持独立，左边的短输入线与右边的长输入线只隔一格 */
    private void installSeparate() {
        place(separate, 0);
        place(separate, 1);
        separate.control("sapphire_lever", 0, -1);
        separate.control("sapphire_lever", -1, 0);
        separate.wire(-1, 1);
        separate.wire(-2, 1);
        separate.control("sapphire_lever", -3, 1);
        check(separate, hasPin(separate, 1, "CLK"), "相邻的存储位不应自动拼接");
        // 独立存储位的输出线仍可拐弯
        separate.wire(1, 0);
        separate.wire(1, -1);
    }

    /** 按不同次序驱动两块未连接的板，检查错开摆放的拉杆和独立时钟 */
    private void checkSeparate(int tick) {
        if (tick == 0) {
            separate.drive(-1, 0, true);
        }
        if (tick == 4) {
            check(separate, !highAt(0, 1), "长线从相邻短线取电");
            separate.drive(-3, 1, true);
            separate.drive(0, -1, true);
        }
        if (tick == 8) {
            check(separate, highAt(0, 0) && !highAt(0, 1), "独立时钟之间串电");
            check(separate, highAt(1, -1), "独立存储单元无法拐弯输出");
            // 腾出右板的时钟口，确认原来的板不再参与采样
            separate.put(separate.at(0, 0), Blocks.AIR.defaultBlockState());
            separate.control("sapphire_lever", 0, 0);
        }
        if (tick == 12) {
            separate.drive(0, 0, true);
        }
        if (tick == 16) {
            check(separate, highAt(0, 1), "右板的独立时钟未采样");
        }
    }

    /** 读出单独布线测试中的存储位或地面粉线 */
    private boolean highAt(int forward, int right) {
        BlockPos pos = separate.at(forward, right);
        return separate.level.getBlockState(pos).getValue(BlockStateProperties.POWERED);
    }

    /** 前一位的 Q 接后一位的 D，反向顺序安装以检查采样是否受放置顺序影响 */
    private void installShift() {
        for (int bit = BITS - 1; bit >= 0; bit = bit - 1) {
            place(shift, shift.at(bit, 0));
            shift.wire(bit, -1);
        }
        shift.control("sapphire_lever", 0, -2);
        shift.control("sapphire_lever", -1, 0);
    }

    /** 每个周期只有两刻，一个单独的高位应逐拍右移，不能一拍跑完整行 */
    private void shiftBits(int tick) {
        if (tick >= 14) {
            return;
        }
        shift.drive(-1, 0, tick == 0);
        shift.drive(0, -2, tick % 2 == 0);
        if (tick >= 2 && tick % 2 == 0) {
            int position = tick / 2 - 1;
            int expected = 0;
            if (position < BITS) {
                expected = 1 << position;
            }
            int actual = 0;
            for (int bit = 0; bit < BITS; bit = bit + 1) {
                BlockState cell = shift.level.getBlockState(shift.at(bit, 0));
                if (cell.getValue(MemoryBoard.OUTPUT)) {
                    actual = actual + (1 << bit);
                }
            }
            check(shift, actual == expected, "两刻时钟移位错误，期望 " + expected + " 实际 " + actual);
        }
    }

    /** 按本地横坐标安装一位，正面朝向与整个试验台一致 */
    private void place(Circuit row, int bit) {
        place(row, row.at(0, bit));
    }

    /** 横向拼接和纵向移位都在真实的承重面上放置同一种存储单元 */
    private void place(Circuit row, BlockPos pos) {
        row.support(pos);
        BlockState state = GameBridge.block("memory_cell").defaultBlockState();
        row.put(pos, state.setValue(MemoryBoard.FRONT, row.front));
    }

    /** 切换指定接缝，使用和玩家点击相同的双端校验 */
    private void link(Circuit row, int left) {
        RegisterLinks.toggle(row.level, row.at(0, left), row.at(0, left + 1));
    }

    /** 直接检查与粉线相接的物理面，拼接后的内侧应保持断开 */
    private boolean hasPin(Circuit row, int bit, String name) {
        BlockState state = row.level.getBlockState(row.at(0, bit));
        MemoryBoard cell = (MemoryBoard) state.getBlock();
        Direction face = row.front;
        if (name.equals("D")) {
            face = row.front.getOpposite();
        } else if (name.equals("CLK")) {
            face = row.front.getCounterClockWise();
        } else if (name.equals("RST")) {
            face = row.front.getClockWise();
        }
        return cell.connects(state, face);
    }

    /** 位号零放最低位，按同样的顺序读回结果 */
    private void setData(Circuit row, int value) {
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            row.drive(-LENGTH - 1, bit, (value & (1 << bit)) != 0);
        }
    }

    /** 汇总四个 Q 端的实际输出 */
    private int rowValue(Circuit row) {
        int value = 0;
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            var state = row.level.getBlockState(row.at(0, bit));
            if (state.getValue(MemoryBoard.OUTPUT)) {
                value = value + (1 << bit);
            }
        }
        return value;
    }

    /** 同一时刻检查存储位和外部整段输出线 */
    private void checkOutput(Circuit row, int expected) {
        int actual = rowValue(row);
        check(row, actual == expected, "寄存器应为 " + expected + "，实际为 " + actual);
        checkWires(row, 1, expected);
    }

    /** 各位之间没有空格，任意一根旁线误亮都报出具体位置 */
    private void checkWires(Circuit row, int side, int value) {
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            boolean expected = (value & (1 << bit)) != 0;
            for (int distance = 1; distance <= LENGTH; distance = distance + 1) {
                BlockPos pos = row.at(side * distance, bit);
                BlockState wire = row.level.getBlockState(pos);
                boolean high = wire.getValue(BlockStateProperties.POWERED);
                check(row, high == expected, "粉线串位 " + pos + "，数据 " + value);
            }
        }
    }

    /** 定位发生问题的朝向和游戏刻 */
    private void check(Circuit row, boolean valid, String reason) {
        if (!valid) {
            throw new IllegalStateException("存储单元 " + row.front + " 第 " + age + " 刻 " + reason);
        }
    }
}
