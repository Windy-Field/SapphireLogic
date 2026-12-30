package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.content.machine.DelayBody;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.signal.CrystalClock;
import dev.sapphirelogic.tools.signal.DelayLine;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 用同一条时间线对比延时板两边的亮灭，暂停后仍能逐档查看 */
final class DelayGuide {
    private static final int[] DELAYS = {DelayLine.MIN, DelayLine.MAX, 14};
    private static final int START = 10;
    private static final int FAST_CLOCK = 2;

    /** 先看按钮推迟一秒的效果，再换成短于延时的连续脉冲 */
    static void show(Demo demo) {
        Scene scene = demo.scene;
        scene.view(6.2F, 2.65F, 0.28F);
        scene.angle(-6, 48);
        scene.floor(-2, 2, 0, 0);
        int delay = DELAYS[demo.step];
        int elapsed = demo.tick - START;
        boolean repeating = demo.step == 2;
        boolean input = high(elapsed, repeating);
        int outputTick = elapsed - delay;
        boolean output = high(outputTick, repeating);
        source(scene, repeating, input, elapsed);
        scene.wire(-1, 0, input, true);
        var plate = Scene.state("sapphire_delay");
        plate = plate.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        plate = plate.setValue(DelayBody.DELAY, delay);
        scene.block(0, 0, 0, plate.setValue(BlockStateProperties.POWERED, output));
        scene.wire(1, 0, output, true);
        scene.lamp(2, 0, lit(outputTick, repeating));
        demo.explain(demo.step + 1);
        String before = demo.text("输入 ", "Input ") + SignalTable.bit(input);
        String after = demo.text("输出 ", "Output ") + SignalTable.bit(output);
        demo.status(before + "    →    " + label(demo, delay) + "    →    " + after);
        for (int step = 0; step < DELAYS.length; step = step + 1) {
            demo.jump(label(demo, DELAYS[step]), step);
        }
    }

    /** 还没到第一次按键时，两侧都没有信号 */
    private static boolean high(int tick, boolean repeating) {
        if (tick < 0) {
            return false;
        }
        if (!repeating) {
            return tick < SapphireButton.PULSE_TICKS;
        }
        int period = CrystalClock.period(FAST_CLOCK);
        return tick % period < period / 2;
    }

    /** 熄灭前会再亮四刻，只要这期间重新通电，灯就没有暗下去的机会 */
    private static boolean lit(int tick, boolean repeating) {
        for (int age = 0; age <= SapphireLamp.OFF_DELAY; age = age + 1) {
            if (high(tick - age, repeating)) {
                return true;
            }
        }
        return false;
    }

    /** 前两步只按一次按钮，最后一步让振荡器连续发出短脉冲 */
    private static void source(Scene scene, boolean repeating, boolean input, int elapsed) {
        if (repeating) {
            var clock = Scene.state("amethyst_oscillator");
            clock = clock.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
            if (elapsed >= 0) {
                clock = CrystalClock.preview(clock, FAST_CLOCK, input);
            }
            scene.block(-2, 0, 0, clock);
        } else {
            var button = Scene.state("sapphire_button");
            button = button.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
            scene.block(-2, 0, 0, button.setValue(BlockStateProperties.POWERED, input));
        }
    }

    /** 读数和步骤按钮采用同一单位 */
    private static String label(Demo demo, int delay) {
        if (delay == 1) {
            return demo.text("1 刻", "1 tick");
        }
        return delay + demo.text(" 刻", " ticks");
    }
}
