package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.logic.GateBlock;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.wire.CircuitProbe;
import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 从游戏里按按钮、拨动自动杆，检查二进制和十进制两套面板 */
final class Panel extends SiteFrame {
    private static final int[] DISPLAY = {-5, -3, -1, 1};
    private static final int[] COLUMNS = {-36, -32, -28, -24, -20, -16};
    private static final int[] ROWS = {16, 24, 32, 40};
    private static final String[] DEFAULT = {"000101", "010110", "100100", "110010"};
    private static final String[] OVERFLOW = {"001111", "010001", "110001", "101111"};
    private static final String[] DIGITS = {
            "abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg"
    };
    private final ServerLevel level;
    private int errors;

    /** 方位和原点都来自自然生成的拼图记录 */
    Panel(ServerLevel level, BlockPos origin, Rotation rotation) {
        super(origin, rotation);
        this.level = level;
    }

    /** 每座建筑独立完成四次单步、停机、复位与自动模式 */
    void operate(int tick) {
        if (tick == 220) {
            hardware();
            result(0, 0, false);
        }
        if (tick == 240 || tick == 310 || tick == 380 || tick == 450 || tick == 520) {
            press(0);
        }
        if (tick == 290) {
            result(5, 1, false);
        }
        if (tick == 360) {
            result(11, 2, false);
        }
        if (tick == 430) {
            result(15, 3, false);
        }
        if (tick == 500 || tick == 570) {
            result(13, 4, false);
        }
        if (tick == 590 || tick == 1020) {
            press(-3);
        }
        if (tick == 650) {
            result(0, 0, false);
            toggle(3, 39);
        }
        if (tick == 970) {
            result(13, 4, false);
            toggle(3, 39);
        }
        if (tick == 1090) {
            result(0, 0, false);
        }
    }

    /** 实际拨动程序区拉杆，先检查进借位，再恢复示例供玩家接手 */
    void reprogram(int tick) {
        if (tick == 180) {
            hardware();
            result(0, 0, false);
            program(OVERFLOW);
        }
        if (tick == 220 || tick == 290 || tick == 360 || tick == 430) {
            press(0);
        }
        if (tick == 270) {
            result(15, 1, false);
        }
        if (tick == 340) {
            result(0, 2, true);
        }
        if (tick == 410) {
            result(15, 3, true);
        }
        if (tick == 480) {
            result(0, 4, false);
        }
        if (tick == 510) {
            program(DEFAULT);
            press(-3);
        }
        if (tick == 580) {
            result(0, 0, false);
        }
    }

    /** 只拨动与目标程序不同的拉杆，实际读回全部二十四位 */
    private void program(String[] words) {
        for (int row = 0; row < ROWS.length; row = row + 1) {
            for (int column = 0; column < COLUMNS.length; column = column + 1) {
                int x = COLUMNS[column];
                int z = ROWS[row];
                boolean expected = words[row].charAt(column) == '1';
                BlockPos pos = at(x, 0, z);
                if (level.getBlockState(pos).getValue(BlockStateProperties.POWERED) != expected) {
                    toggle(x, z);
                }
                if (level.getBlockState(pos).getValue(BlockStateProperties.POWERED) != expected) {
                    errors = errors + 1;
                }
            }
        }
        System.out.println("COURT PROGRAM " + String.join(" ", words));
    }

    /** 检查转向后的暗门、梯井和箱盖空间，只在验证副本中读取一次奖励 */
    void vault(boolean open) {
        BlockPos hatch = at(0, 1, -43);
        BlockPos chest = at(0, -2, -42);
        if (!level.getBlockState(hatch).is(Blocks.DARK_OAK_TRAPDOOR)) {
            throw new IllegalStateException("暗门位置错误 " + hatch);
        }
        for (int step = 1; step <= 3; step = step + 1) {
            if (!level.getBlockState(hatch.below(step)).is(Blocks.LADDER)) {
                throw new IllegalStateException("检修梯断开 " + hatch.below(step));
            }
        }
        if (!(level.getBlockEntity(chest) instanceof RandomizableContainer box)) {
            throw new IllegalStateException("零号寄存匣缺失 " + chest);
        }
        if (!level.isEmptyBlock(chest.above()) || level.getBlockState(chest).getMenuProvider(level, chest) == null) {
            throw new IllegalStateException("箱盖被挡住 " + chest);
        }
        if (!open) {
            return;
        }
        var table = box.getLootTable();
        if (table == null || !table.identifier().toString().equals("sapphirelogic:chests/resonance/tide_court")) {
            throw new IllegalStateException("战利品表错误 " + chest);
        }
        box.unpackLootTable(null);
        int crystals = 0;
        int apples = 0;
        int devices = 0;
        for (int slot = 0; slot < box.getContainerSize(); slot = slot + 1) {
            var stack = box.getItem(slot);
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (id.equals("sapphirelogic:sapphire")) {
                crystals = crystals + stack.getCount();
            } else if (id.equals("minecraft:enchanted_golden_apple")) {
                apples = apples + stack.getCount();
            } else if (id.equals("sapphirelogic:amethyst_oscillator")) {
                devices = devices + stack.getCount();
            }
        }
        System.out.println("COURT VAULT " + chest + " gems=" + crystals + " apples=" + apples + " clocks=" + devices);
        if (crystals < 8 || apples < 1 || devices < 1 || box.getLootTable() != null) {
            errors = errors + 1;
        }
    }

    /** 逐格核实主板、译码器及面板的真实元件数量 */
    void hardware() {
        CircuitProbe probe = new CircuitProbe(level);
        int gates = 0;
        int dust = 0;
        int crossings = 0;
        int lamps = 0;
        int switches = 0;
        int buttons = 0;
        for (int x = -41; x <= 40; x = x + 1) {
            for (int z = -33; z <= 44; z = z + 1) {
                for (int y = -1; y <= 21; y = y + 1) {
                    BlockPos pos = at(x, y, z);
                    var state = level.getBlockState(pos);
                    var block = state.getBlock();
                    if (block instanceof GateBlock gate) {
                        probe.gate(pos, state, gate);
                        gates = gates + 1;
                    }
                    if (block instanceof SapphireWireBlock) {
                        probe.wire(pos, state);
                        dust = dust + 1;
                    }
                    if (block instanceof CrossingBlock) {
                        probe.wire(pos, state);
                        dust = dust + 2;
                        crossings = crossings + 1;
                    }
                    if (block instanceof SapphireLamp) {
                        lamps = lamps + 1;
                    }
                    if (block instanceof LeverBlock) {
                        switches = switches + 1;
                    }
                    if (block instanceof ButtonBlock) {
                        buttons = buttons + 1;
                    }
                }
            }
        }
        errors = errors + probe.mistakes();
        System.out.println("COURT PARTS " + gates + " " + dust + " " + lamps + " " + switches + " " + buttons + " crossings=" + crossings);
        if (gates != 215 || dust != 5063 || crossings != 40 || lamps != 106 || switches != 25 || buttons != 2) {
            errors = errors + 1;
        }
    }

    /** 比较四位输出、进借位、停机、左右数字、取指灯条和停机星 */
    void result(int value, int next, boolean carry) {
        int before = errors;
        int observed = 0;
        for (int index = 0; index < 4; index = index + 1) {
            int weight = 8 >> index;
            if (lamp(DISPLAY[index], 0, 33, (value & weight) != 0)) {
                observed = observed + weight;
            }
            horizontal(-10, 16 - index * 3, next == index);
            horizontal(10, 16 - index * 3, next == index);
        }
        boolean done = next == 4;
        lamp(3, 0, 33, carry);
        lamp(5, 0, 33, done);
        digit(-4, value / 10);
        digit(4, value % 10);
        vertical(0, 20, done);
        lamp(-1, 20, 13, done);
        lamp(1, 20, 13, done);
        System.out.println("COURT READ expected=" + value + " actual=" + observed + " row=" + next
                + " carry=" + carry + " differences=" + (errors - before));
    }

    /** 返回本次实机试验的差异数 */
    int failures() {
        return errors;
    }

    /** 在局部坐标按下模组原有的按钮 */
    private void press(int x) {
        BlockPos pos = at(x, 0, 39);
        var state = level.getBlockState(pos);
        ButtonBlock button = (ButtonBlock) state.getBlock();
        button.press(state, level, pos, null);
    }

    /** 拨动现有拉杆，不能直接写入输出或寄存器 */
    void toggle(int x, int z) {
        BlockPos pos = at(x, 0, z);
        var state = level.getBlockState(pos);
        LeverBlock lever = (LeverBlock) state.getBlock();
        lever.pull(state, level, pos, null);
    }

    /** 使用独立的标准七段字形对照实际灯窗 */
    private void digit(int x, int number) {
        String segments = DIGITS[number];
        horizontal(x, 15, segments.contains("a"));
        vertical(x + 2, 13, segments.contains("b"));
        vertical(x + 2, 9, segments.contains("c"));
        horizontal(x, 7, segments.contains("d"));
        vertical(x - 2, 9, segments.contains("e"));
        vertical(x - 2, 13, segments.contains("f"));
        horizontal(x, 11, segments.contains("g"));
    }

    /** 横笔的三盏灯在同一排 */
    private void horizontal(int x, int y, boolean lit) {
        for (int step = -1; step <= 1; step = step + 1) {
            lamp(x + step, y, 14, lit);
        }
    }

    /** 竖笔的上下灯退后一格 */
    private void vertical(int x, int y, boolean lit) {
        lamp(x, y - 1, 13, lit);
        lamp(x, y, 14, lit);
        lamp(x, y + 1, 13, lit);
    }

    /** 一盏灯一个检查点，输出少量现场坐标用于排错 */
    private boolean lamp(int x, int y, int z, boolean expected) {
        BlockPos pos = at(x, y, z);
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SapphireLamp)) {
            throw new IllegalStateException("灯位 " + pos + " 实际方块为 " + state.getBlock());
        }
        boolean actual = state.getValue(BlockStateProperties.LIT);
        if (actual != expected) {
            if (errors < 8) {
                System.out.println("COURT PIXEL " + pos + " expected=" + expected + " actual=" + actual);
            }
            errors = errors + 1;
        }
        return actual;
    }
}
