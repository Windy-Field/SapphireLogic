package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 预览中的 D、Q 分开保存，时钟上升时所有存储位同时采样 */
final class Storage {
    private static final int CLOCK = 256;
    private static final int RESET = 512;
    private static final int OUTPUT = 16;
    private static final int[] DATA = {13, 13, 2, 2, 2, 2};
    private static final int[] SAVED = {0, 13, 13, 13, 2, 0};
    private static final int[] CONTROLS = {0, CLOCK, CLOCK, 0, CLOCK, RESET};

    /** 保留输入和控制端，写入时仅替换 Q 的四个数位 */
    private static int write(int state) {
        int pins = state & (CLOCK | RESET);
        int input = state & 15;
        if ((state & RESET) != 0) {
            return pins + input;
        }
        return pins + input + input * OUTPUT;
    }

    /** 复位松开时不立即写入，仍需一次新的上升沿 */
    private static void controls(Demo demo, int state) {
        boolean clock = (state & CLOCK) != 0;
        boolean reset = (state & RESET) != 0;
        int next = state ^ CLOCK;
        if (!clock) {
            next = write(next);
        }
        demo.control("CLK " + SignalTable.bit(clock), next, clock);
        int cleared = state ^ RESET;
        if (!reset) {
            cleared = write(cleared);
        }
        demo.control("RST " + SignalTable.bit(reset), cleared, reset);
    }

    /** 在同一块板上依次写入、保持、清零和解除复位 */
    static void cell(Demo demo) {
        int[] sequence = {1, 1 + OUTPUT + CLOCK, OUTPUT + CLOCK, OUTPUT, RESET + CLOCK, CLOCK};
        int state = demo.value(sequence[demo.step]);
        boolean input = (state & 1) != 0;
        boolean stored = (state & OUTPUT) != 0;
        boolean clock = (state & CLOCK) != 0;
        boolean reset = (state & RESET) != 0;
        Scene scene = demo.scene;
        scene.angle(-12, 46);
        scene.view(6.4F, 5.7F, 0.35F);
        scene.floor(-2, 2, -2, 2);
        scene.lever(0, 2, input);
        scene.lever(-2, 0, clock);
        scene.lever(2, 0, reset);
        scene.wire(0, 1, input, false);
        scene.wire(0, -1, stored, false);
        scene.wire(-1, 0, clock, true);
        scene.wire(1, 0, reset, true);
        scene.lamp(0, -2, stored);
        var cell = Scene.state("memory_cell").setValue(MemoryBoard.OUTPUT, stored);
        scene.block(0, 0, 0, cell.setValue(MemoryBoard.CLOCKED, clock));
        if (reset) {
            demo.explain(4);
            demo.point(2, 0.5F, 0);
        } else if (demo.step == 5 && !stored && clock) {
            demo.explain(5);
            demo.point(-2, 0.5F, 0);
        } else if (stored != input && (clock || stored)) {
            demo.explain(3);
            demo.point(0, 0.45F, 2);
        } else if (clock) {
            demo.explain(2);
            demo.point(0, 0.5F, 0);
        } else {
            demo.point(-2, 0.5F, 0);
        }
        demo.status("D = " + SignalTable.bit(input) + "    →    Q = " + SignalTable.bit(stored));
        demo.control("D " + SignalTable.bit(input), state ^ 1, input);
        controls(demo, state);
    }

    /** 四个后端分别接数据，只有首尾能接入控制线 */
    static void row(Demo demo) {
        int step = demo.step;
        int state = demo.value(DATA[step] + SAVED[step] * OUTPUT + CONTROLS[step]);
        int input = state & 15;
        int output = state / OUTPUT & 15;
        boolean clock = (state & CLOCK) != 0;
        boolean reset = (state & RESET) != 0;
        Scene scene = demo.scene;
        scene.view(8, 5.9F, 0.35F);
        scene.angle(-8, 49);
        scene.floor(-3, 2, -2, 2);
        scene.lever(-3, 0, clock);
        scene.lever(2, 0, reset);
        for (int i = 0; i < 4; i = i + 1) {
            int weight = 8 >> i;
            int x = i - 2;
            boolean on = (input & weight) != 0;
            boolean stored = (output & weight) != 0;
            var cell = Scene.state("memory_cell").setValue(MemoryBoard.OUTPUT, stored);
            cell = cell.setValue(MemoryBoard.LEFT, i > 0);
            cell = cell.setValue(MemoryBoard.RIGHT, i < 3);
            scene.block(x, 0, 0, cell.setValue(MemoryBoard.CLOCKED, clock));
            scene.lamp(x, -2, stored);
            scene.wire(x, -1, stored, false);
            scene.wire(x, 1, on, false);
            scene.lever(x, 2, on);
            demo.control("D" + (3 - i), state ^ weight, on);
        }
        if (reset) {
            demo.point(2, 0.48F, 0);
            demo.explain(3);
        } else if (output != 0 || clock) {
            demo.point(-1, 1.1F, -2);
            demo.explain(2);
        } else {
            demo.point(-3, 0.48F, 0);
        }
        controls(demo, state);
        demo.status("D = " + Demo.binary(input) + "      Q = " + Demo.binary(output));
    }

    /** 译码器四个触点的权重严格跟随放置朝向 */
    static void codec(Demo demo) {
        int[] sequence = {8, 12, 13, 15};
        int value = demo.value(sequence[demo.step]);
        Scene scene = demo.scene;
        scene.view(5, 4, 0.48F);
        scene.angle(-10, 53);
        scene.floor(-1, 1, -1, 1);
        var state = Scene.state("sapphire_codec").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        scene.block(0, 0, 0, state.setValue(BlockStateProperties.POWER, value));
        scene.lamp(0, -1, (value & 8) != 0);
        scene.lamp(-1, 0, (value & 4) != 0);
        scene.lamp(0, 1, (value & 2) != 0);
        scene.lamp(1, 0, (value & 1) != 0);
        String digit = Integer.toHexString(value).toUpperCase(java.util.Locale.ROOT);
        demo.status(Demo.binary(value) + "      " + value + "      " + digit);
        demo.weights(value);
    }
}
