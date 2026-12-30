package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.content.machine.ReaderBlock;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.signal.CrystalClock;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 用实际振荡器、读带机和亮灭中的线路演示时间关系 */
public final class Timing {
    private static final int[] SAMPLES = {0x88, 0xCC, 0xDD};
    private static final int BEAT = 10;

    /** 振荡器和指示灯取自同一条时间线，灯的余亮持续四刻 */
    static void clock(Demo demo) {
        int index = (4 + demo.step) % CrystalClock.rateCount();
        int period = CrystalClock.period(index);
        int phase = demo.tick % period;
        boolean on = phase < period / 2;
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        var source = Scene.state("amethyst_oscillator").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        scene.block(-2, 0, 0, CrystalClock.preview(source, index, on));
        for (int x = -1; x <= 1; x = x + 1) {
            scene.wire(x, 0, on, true);
        }
        scene.lamp(2, 0, phase < period / 2 + SapphireLamp.OFF_DELAY);
        demo.point(-2, 0.64F, 0);
        if (period / 2 <= SapphireLamp.OFF_DELAY) {
            demo.explain(2);
        }
        demo.status(period + demo.text(" 刻", " ticks") + "    ·    " + (20.0 / period) + " Hz    ·    " + SignalTable.bit(on));
        for (int i = 0; i < CrystalClock.rateCount(); i = i + 1) {
            int slot = Math.floorMod(i - 4, CrystalClock.rateCount());
            demo.jump(String.valueOf(CrystalClock.period(i)), slot);
        }
    }

    /** 读头从左向右走过八个孔，点下方的开关可以改变每一拍 */
    static void tape(Demo demo) {
        int code = demo.value(SAMPLES[demo.step]);
        int head = (demo.tick / BEAT) % TapeCode.LENGTH;
        boolean high = TapeCode.high(code, head);
        Scene scene = demo.scene;
        scene.view(9, 4, 0.3F);
        scene.angle(-10, 30);
        scene.floor(-3, 3, 0, 0);
        reader(scene, -2, 0, code, head);
        for (int x = -1; x <= 1; x = x + 1) {
            scene.wire(x, 0, high, true);
        }
        scene.lamp(2, 0, high);
        holes(demo, code, head);
        demo.status(TapeCode.label(code) + "    ·    " + (head + 1) + " / 8    ·    Q = " + SignalTable.bit(high));
    }

    /** 组合版的透镜页沿用读带机相同的孔位权重 */
    public static void holes(Demo demo, int code, int head) {
        for (int slot = 0; slot < TapeCode.LENGTH; slot = slot + 1) {
            float x = (slot - 3.5F) * 0.72F;
            boolean high = TapeCode.high(code, slot);
            var material = Blocks.SMOOTH_QUARTZ;
            if (high) {
                material = Scene.state("minecraft:blue_concrete").getBlock();
            }
            demo.scene.piece(x, -0.16F, 1.36F, 0.65F, 0.15F, 0.64F, material.defaultBlockState());
            if (slot == head) {
                demo.point(x, 0.07F, 1.36F);
            }
            demo.control(SignalTable.bit(high), code ^ TapeCode.weight(slot), high);
        }
    }

    /** 只提交局部副本，读头位置和正面输出随同一个孔变化 */
    public static void reader(Scene scene, int x, int z, int code, int head) {
        var model = Scene.state(CircuitGuide.READER);
        model = model.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        model = model.setValue(ReaderBlock.LOADED, true).setValue(ReaderBlock.HEAD, head);
        scene.block(x, 0, z, model.setValue(BlockStateProperties.POWERED, TapeCode.high(code, head)));
    }
}
