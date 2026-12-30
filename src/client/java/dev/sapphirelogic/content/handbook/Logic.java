package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.logic.GatePrograms;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

import java.util.List;

/** 手册与装配台共用门的编码和真值计算 */
final class Logic {
    static final List<String> names = List.of("and_gate", "or_gate", "xor_gate", "nand_gate",
            "nor_gate", "xnor_gate", "not_gate");
    private static final List<GatePlan> PLANS = GatePrograms.load();
    private static final int[] CODES = {0, 2, 4, 1, 3, 5, GatePrograms.INVERTER};

    /** 选门时只有成品改变，材料仍然留在装配台左侧 */
    static void bench(Demo demo) {
        int[] sequence = {0, 1, 4, GatePrograms.INVERTER};
        int code = demo.value(sequence[demo.step]);
        GatePlan plan = PLANS.get(code);
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        scene.block(0, 0, 0, "assembly_bench");
        scene.item(-1.6F, 1.44F, 0, "sapphire_dust", 0.65F);
        scene.item(-1.6F, 0.79F, 0, "copper_wire", 0.65F);
        scene.item(-1.6F, 0.24F, 0, "sapphire_contact", 0.65F);
        scene.block(2, demo.drop(), 0, plan.result);
        demo.point(2, 0.4F, 0);
        String title = Scene.state(plan.result).getBlock().getName().getString();
        if (code == GatePrograms.INVERTER) {
            demo.explain(2);
            demo.status("2 / 1 / 2   →   " + title);
            demo.control(demo.text("切回双输入", "Two inputs"), 0, false);
        } else {
            demo.status("2 / 1 / 3   →   " + title);
            boolean[] switches = GatePrograms.positions(code);
            String[] labels = {"A", "B", "Y"};
            for (int i = 0; i < labels.length; i = i + 1) {
                demo.control(labels[i] + " " + SignalTable.bit(switches[i]), GatePrograms.toggle(code, i), switches[i]);
            }
            demo.control(demo.text("非门", "NOT"), GatePrograms.INVERTER, false);
        }
    }

    /** 先自动演示每种门的输出，再允许单独拨动 A、B 比较 */
    static void gates(Demo demo) {
        int index = demo.step;
        GatePlan plan = PLANS.get(CODES[index]);
        boolean single = plan.logic.inputCount() == 1;
        int phase = demo.tick / 16;
        int inputs = demo.value(phase);
        boolean left = (inputs & 1) != 0;
        boolean right = (inputs & 2) != 0;
        boolean output = plan.logic.evaluate(new boolean[]{left, right});
        Scene scene = demo.scene;
        scene.view(6.2F, 4.9F, 0.3F);
        scene.angle(-18, 37);
        scene.floor(-2, 2, -2, 1);
        if (single) {
            scene.lever(0, 1, left);
            demo.explain(7, 8);
        } else {
            scene.lever(-2, 0, left);
            scene.lever(2, 0, right);
            scene.wire(-1, 0, left, true);
            scene.wire(1, 0, right, true);
            demo.explain(index + 1);
        }
        scene.block(0, 0, 0, Scene.state(plan.result).setValue(BlockStateProperties.POWERED, output));
        scene.wire(0, -1, output, false);
        scene.lamp(0, -2, output);
        demo.point(0, 0.2F, 0);
        demo.status(demo.label(index + 1) + "     Y = " + SignalTable.bit(output));
        if (single) {
            demo.status("NOT     Y = " + SignalTable.bit(output));
        }
        demo.control("A " + SignalTable.bit(left), inputs ^ 1, left);
        if (!single) {
            demo.control("B " + SignalTable.bit(right), inputs ^ 2, right);
        }
        demo.jump(demo.text("换门", "Next gate"), (index + 1) % CODES.length);
    }

    /** 用后面一整条横线把两个输入连起来，拆掉中间一格后只有 A 保持通电 */
    static void crossed(Demo demo) {
        Scene scene = demo.scene;
        scene.view(6.6F, 5.7F, 0.25F);
        scene.angle(-12, 50);
        scene.floor(-2, 2, -2, 2);
        boolean joined = demo.step == 0;
        boolean second = demo.step == 2;
        boolean right = joined || second;
        scene.lever(-2, 0, true);
        scene.lever(2, 0, second);
        for (int side : new int[]{-1, 1}) {
            boolean on = side < 0 || right;
            var corner = Scene.state("sapphire_dust").setValue(BlockStateProperties.POWERED, on);
            corner = corner.setValue(RedstoneWireBlock.NORTH, RedstoneSide.SIDE);
            if (side < 0) {
                corner = corner.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE);
            } else {
                corner = corner.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
            }
            scene.block(side, 0, 2, corner);
            scene.wire(side, 1, on, false);
            var fork = corner.setValue(RedstoneWireBlock.NORTH, RedstoneSide.NONE);
            fork = fork.setValue(RedstoneWireBlock.SOUTH, RedstoneSide.SIDE);
            fork = fork.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
            scene.block(side, 0, 0, fork.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE));
        }
        if (joined) {
            scene.wire(0, 2, true, true);
        }
        scene.block(0, 0, 0, Scene.state("and_gate").setValue(BlockStateProperties.POWERED, right));
        scene.wire(0, -1, right, false);
        scene.lamp(0, -2, right);
        demo.point(0, 0.1F, 2);
        if (!joined) {
            demo.explain(2);
        }
        demo.status("A = 1     B = " + SignalTable.bit(right) + "     Y = " + SignalTable.bit(right));
        demo.jump(demo.text("接回横线", "Restore link"), 0);
        demo.jump(demo.text("拆掉横线", "Cut link"), 1);
        demo.jump(demo.text("打开 B", "Switch B on"), 2);
    }
}
