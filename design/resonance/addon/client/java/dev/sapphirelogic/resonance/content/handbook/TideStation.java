package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.logic.GatePrograms;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/** 按照遗迹里的开关位置和光窗顺序，重现修复、读数和单步演算 */
final class TideStation {
    private static final List<GatePlan> GATES = GatePrograms.load();
    private static final String LETTERS = "HELP";
    private static final int[] NUMBERS = {0, 8, 15, 13};
    private static final int[] PROGRAM = {0b000101, 0b010110, 0b100100, 0b110010};

    /** 钟楼记录操作方法，工坊给出纸带，观潮闸用不同高度的水尺表示位权 */
    static void clues(Demo demo) {
        Scene scene = demo.scene;
        scene.view(8, 5.6F, 1.15F);
        scene.floor(-2, 2, 0, 0);
        if (demo.step == 0) {
            scene.item(-1, 0.85F + demo.drop(), 0, "minecraft:bell", 1.65F);
            scene.item(1, 0.85F, 0, "minecraft:written_book", 1.25F);
            demo.point(-1, 1.5F, 0);
        } else if (demo.step == 1) {
            scene.block(-1, 0, 0, Blocks.LOOM);
            for (int bit = 0; bit < 6; bit = bit + 1) {
                boolean set = (PROGRAM[0] & (32 >> bit)) != 0;
                scene.lever(0.05F + bit * 0.52F, 0, set);
            }
            demo.status("00   0101    →    5");
        } else {
            for (int index = 0; index < 4; index = index + 1) {
                int x = index - 2;
                for (int height = 0; height < index; height = height + 1) {
                    scene.block(x, height, 0, Blocks.STONE_BRICKS);
                }
                boolean lit = (13 & (1 << index)) != 0;
                var lamp = Scene.state("sapphire_lamp").setValue(BlockStateProperties.LIT, lit);
                scene.block(x, index, 0, lamp);
            }
            demo.status("1  +  4  +  8  =  13");
        }
        demo.explain(demo.step + 1);
        for (int i = 0; i < 3; i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 断线只影响左侧输入，补粉之后可以手动切换两只拉杆 */
    static void relay(Demo demo) {
        int selection = 0;
        if (demo.step == 2) {
            selection = 4;
        }
        GatePlan gate = GATES.get(selection);
        int switches = demo.value(3);
        boolean left = (switches & 2) != 0;
        boolean right = (switches & 1) != 0;
        boolean linked = demo.step > 0;
        boolean result = gate.logic.evaluate(new boolean[]{left && linked, right});
        Scene scene = demo.scene;
        scene.view(7, 5, 0.3F);
        scene.angle(-15, 42);
        scene.floor(-3, 3, -2, 1);
        scene.lever(-3, 0, left);
        scene.lever(3, 0, right);
        scene.wire(-2, 0, left, true);
        if (linked) {
            scene.wire(-1, 0, left, true);
        }
        scene.piece(-1, -0.145F, 0, 1, 0.15F, 1, Scene.state("minecraft:white_concrete"));
        scene.wire(1, 0, right, true);
        scene.wire(2, 0, right, true);
        scene.block(0, 0, 0, Scene.state(gate.result).setValue(BlockStateProperties.POWERED, result));
        scene.wire(0, -1, result, false);
        scene.lamp(0, -2, result);
        demo.point(-1, 0.12F, 0);
        demo.explain(demo.step + 1);
        demo.status(demo.label(demo.step + 1) + "     Y = " + SignalTable.bit(result));
        demo.control("A " + SignalTable.bit(left), switches ^ 2, left);
        demo.control("B " + SignalTable.bit(right), switches ^ 1, right);
        demo.jump(demo.text("补线", "Repair"), 1);
        demo.jump(demo.text("东台", "East"), 2);
    }

    /** 北墙四行光窗按从上到下的次序读出，一个亮窗对应一个二进制位 */
    static void archive(Demo demo) {
        Scene scene = demo.scene;
        scene.view(12, 7.3F, 2.73F);
        scene.angle(-7, 9);
        int row = Math.clamp(demo.step - 1, 0, LETTERS.length() - 1);
        for (int line = 0; line < LETTERS.length(); line = line + 1) {
            int value = LETTERS.charAt(line);
            float y = (LETTERS.length() - 1 - line) * 1.5F;
            for (int bit = 0; bit < TapeCode.LENGTH; bit = bit + 1) {
                var window = Scene.state("minecraft:black_concrete").getBlock();
                if (TapeCode.high(value, bit)) {
                    window = Blocks.SEA_LANTERN;
                }
                scene.block(bit - 3.5F, y, 0, window);
            }
            scene.piece(0, y - 0.24F, 0, 8, 0.23F, 1, Blocks.GOLD_BLOCK.defaultBlockState());
            if (row == line && demo.step < 5) {
                demo.point(-4.63F, y, 0);
            }
        }
        if (demo.step == 0) {
            demo.explain(1);
            demo.status("64 + 8 = 72    →    H");
        } else if (demo.step <= LETTERS.length()) {
            demo.explain(2);
            int code = LETTERS.charAt(row);
            demo.status(TapeCode.label(code) + "    →    " + code + "    →    " + LETTERS.charAt(row));
        } else {
            demo.explain(3);
            demo.status(LETTERS);
        }
        for (int i = 0; i < LETTERS.length(); i = i + 1) {
            demo.jump(String.valueOf(i + 1), i + 1);
        }
        demo.jump(demo.text("译文", "Message"), 5);
    }

    /** 和断环前一样，四个开关从左到右按八、四、二、一加总 */
    static void ring(Demo demo) {
        int sum = demo.value(NUMBERS[demo.step]);
        Scene scene = demo.scene;
        scene.view(8, 6.1F, 1.11F);
        scene.angle(-12, 29);
        scene.floor(-3, 3, -1, 1);
        for (int side : new int[]{-1, 1}) {
            for (int y = 0; y < 3; y = y + 1) {
                scene.block(side * 2, y, -1, Blocks.POLISHED_DEEPSLATE);
            }
            scene.block(side, 3, -1, "minecraft:cut_copper");
        }
        for (int i = 0; i < 4; i = i + 1) {
            boolean on = (sum & (8 >> i)) != 0;
            scene.lever(i - 1.5F, 1, on);
            scene.lamp(i - 1.5F, 0, on);
        }
        if (sum == 13) {
            scene.block(3, 0, 0, Blocks.BARREL);
            demo.point(3, 1, 0);
            demo.explain(3);
        } else if (sum > 13) {
            demo.explain(2);
        } else {
            demo.explain(1);
        }
        demo.status(Demo.binary(sum) + "     →     " + sum + " / 13");
        demo.weights(sum);
    }

    /** 每条指令都从两个操作位和四个数据位解码，修改最后一孔后重新演算 */
    static void program(Demo demo) {
        boolean changed = demo.value(0) == 1;
        Scene scene = demo.scene;
        scene.view(13, 6.8F, 0.72F);
        scene.angle(-7, 50);
        scene.floor(-5, 5, -2, 2);
        int value = 0;
        for (int line = 0; line < PROGRAM.length; line = line + 1) {
            int code = PROGRAM[line];
            if (changed && line == PROGRAM.length - 1) {
                code = code ^ 1;
            }
            for (int bit = 0; bit < 6; bit = bit + 1) {
                scene.lever(bit - 5, line - 2, (code & (32 >> bit)) != 0);
            }
            if (line < demo.step) {
                value = execute(value, code);
            }
            if (line == demo.step) {
                demo.point(0.92F, 0.06F, line - 2);
            }
        }
        for (int bit = 0; bit < 4; bit = bit + 1) {
            scene.lamp(2 + bit, 0, (value & (8 >> bit)) != 0);
        }
        scene.lamp(5, -2, demo.step == PROGRAM.length);
        demo.explain(demo.step + 1);
        demo.status(demo.step + " / " + PROGRAM.length + "     ·     " + Demo.binary(value) + "  =  " + value);
        demo.jump(demo.text("复位", "Reset"), 0);
        demo.jump(demo.text("单步", "Step"), Math.min(PROGRAM.length, demo.step + 1));
        demo.jump(demo.text("停机", "Finish"), PROGRAM.length);
        if (demo.step == PROGRAM.length) {
            if (changed) {
                demo.control("11 0011", 0, true);
            } else {
                demo.control("11 0010", 1, false);
            }
        }
    }

    /** 四位寄存器只保留结果中的低四位 */
    private static int execute(int value, int code) {
        int number = code & 15;
        int operation = code >> 4;
        if (operation == 0) {
            return number;
        }
        if (operation == 1) {
            return (value + number) & 15;
        }
        if (operation == 2) {
            return value ^ number;
        }
        return (value - number) & 15;
    }
}
