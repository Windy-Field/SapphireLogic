package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.content.handbook.Timing;
import dev.sapphirelogic.resonance.content.engineering.CrystalResonator;
import dev.sapphirelogic.resonance.content.engineering.ResonatorUnit;
import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.ProcessTable;
import dev.sapphirelogic.resonance.tools.engineering.PulseCounter;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.signal.CrystalClock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static dev.sapphirelogic.resonance.content.handbook.ResonanceGuide.ID;

/** 用加工表和实际的逐刻判定演示晶体亮起、匹配节拍、产出成品的过程 */
final class Crystals {
    private static final int BEAT = 10;
    private static final int[] TAPES = {0xCC, 0xCD, 0xDD, 0xEE};
    private static final int REQUIRED = ProcessTable.PULSE_CYCLES;

    /** 对照两种原料的周期，再故意给蓝宝石接上错误的振荡器 */
    static void pulse(Demo demo) {
        String material = "sapphire";
        String tag = "resonator/sapphire";
        if (demo.step == 0) {
            material = "minecraft:amethyst_shard";
            tag = "resonator/amethyst";
        }
        var recipe = MachinePart.recipe(CrystalResonator.ID, tag);
        int rate = 4;
        if (demo.step == 1) {
            rate = 3;
        }
        int period = CrystalClock.period(rate);
        boolean high = demo.tick % period < period / 2;
        var counter = new PulseCounter();
        counter.sample(0, false, recipe);
        for (int tick = 0; tick <= demo.tick; tick = tick + 1) {
            counter.sample(tick + 1, tick % period < period / 2, recipe);
        }
        var source = Scene.state("amethyst_oscillator");
        source = source.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        demo.scene.block(-2, 0, 0, CrystalClock.preview(source, rate, high));
        int cycles = Math.min(REQUIRED, counter.cycles());
        machine(demo, recipe, material, high, cycles);
        if (cycles == REQUIRED) {
            demo.explain(3);
        } else if (period != recipe.ticks()) {
            demo.explain(2);
        } else {
            demo.explain(1);
        }
        demo.period(recipe.ticks());
        demo.status(period + demo.text(" 刻", " ticks") + "    ·    " + count(demo, cycles));
        demo.jump(demo.text("紫水晶", "Amethyst"), 0);
        demo.jump(demo.text("蓝宝石", "Sapphire"), 1);
        demo.jump(demo.text("节拍不符", "Mismatch"), 2);
    }

    /** 先读纸带最后一格，避免把跨越首尾的长亮误算成一个上升沿 */
    static void lens(Demo demo) {
        var recipe = MachinePart.recipe(CrystalResonator.ID, "resonator/glass");
        int code = demo.value(TAPES[demo.step]);
        int head = demo.tick / BEAT % TapeCode.LENGTH;
        boolean high = TapeCode.high(code, head);
        var counter = new PulseCounter();
        counter.sample(0, TapeCode.high(code, TapeCode.LENGTH - 1), recipe);
        for (int tick = 0; tick <= demo.tick; tick = tick + 1) {
            int slot = tick / BEAT % TapeCode.LENGTH;
            counter.sample(tick + 1, TapeCode.high(code, slot), recipe);
        }
        int cycles = Math.min(REQUIRED, counter.cycles());
        Timing.reader(demo.scene, -2, 0, code, head);
        machine(demo, recipe, "minecraft:glass_pane", high, cycles);
        Timing.holes(demo, code, head);
        int note = 2;
        if (code == TAPES[0]) {
            note = 1;
        } else if (code == TAPES[2]) {
            note = 3;
        } else if (cycles > 0 || code == TAPES[3]) {
            note = 4;
        }
        demo.explain(note);
        demo.status(TapeCode.label(code) + "     ·     " + count(demo, cycles));
    }

    /** 保留机身的侧向接线和实际悬晶、光环动画 */
    private static void machine(Demo demo, ProcessTable.Step recipe, String input, boolean high, int cycles) {
        Scene scene = demo.scene;
        scene.view(9, 4.7F, 0.57F);
        scene.angle(-13, 24);
        scene.floor(-3, 3, 0, 0);
        scene.wire(-1, 0, high, true);
        scene.wire(0, 0, high, true);
        int stage = MachineBlock.IDLE;
        if (cycles > 0) {
            stage = ResonatorUnit.MATCHED;
        } else if (high) {
            stage = ResonatorUnit.RECEIVING;
        }
        var unit = new MachinePart(scene, CrystalResonator.ID, 1, 0, 0, Direction.SOUTH, stage);
        unit.slide(demo.time % 60 / 60);
        if (cycles == REQUIRED) {
            scene.item(2.46F, 1, 0, recipe.output().toString(), 1.15F);
        } else {
            scene.item(1, 1.52F + demo.drop(), 0, input, 0.81F);
        }
    }

    /** 光环出现后继续记录已经匹配的完整周期 */
    private static String count(Demo demo, int cycles) {
        return demo.text("连续匹配  ", "Matched cycles  ") + cycles + " / " + REQUIRED;
    }

    /** 振荡器按照工作台的格子摆放，指示灯的四份材料顺序不限 */
    static void products(Demo demo) {
        Scene scene = demo.scene;
        scene.view(8, 4.7F, 0.62F);
        scene.angle(-8, 16);
        scene.floor(-3, 3, 0, 0);
        scene.block(0, 0, 0, Blocks.CRAFTING_TABLE);
        float height = demo.drop();
        String product = "amethyst_oscillator";
        if (demo.step == 0) {
            scene.item(-2, 1.91F + height, 0, ID + WorkshopMaterials.WAFER, 0.76F);
            scene.item(-2, 1.14F, 0, "sapphire_dust", 0.72F);
            for (int side : new int[]{-1, 1}) {
                scene.item(-2 + 0.82F * side, 1.14F, 0, "copper_wire", 0.74F);
            }
            for (int slot = -1; slot <= 1; slot = slot + 1) {
                scene.item(-2 + 0.82F * slot, 0.37F, 0, "minecraft:stone", 0.77F);
            }
        } else {
            product = "sapphire_lamp";
            scene.item(-2.5F, 1.52F + height, 0, ID + WorkshopMaterials.LENS);
            scene.item(-1.5F, 1.52F + height, 0, ID + WorkshopMaterials.GEM);
            scene.item(-2.5F, 0.54F, 0, "minecraft:glowstone_dust");
            scene.item(-1.5F, 0.54F, 0, "minecraft:glowstone_dust");
        }
        if (demo.tick > 12) {
            scene.block(1.5F, 0, 0, product);
            scene.block(2.58F, 0, 0, product);
        }
        demo.explain(demo.step + 1);
        demo.status(MachinePart.itemName(product) + " × 2");
        demo.jump(demo.text("振荡器", "Oscillators"), 0);
        demo.jump(demo.text("指示灯", "Lamps"), 1);
    }
}
