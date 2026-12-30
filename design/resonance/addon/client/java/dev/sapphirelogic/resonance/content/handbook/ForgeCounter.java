package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import net.minecraft.core.Direction;

/** 机房三位计数器的局部特写。手册只改变预览，不接管实际供电 */
final class ForgeCounter {
    private static final int BITS = 3;
    private static final int VALUES = 1 << BITS;
    private static final int STAGES = VALUES + 1;

    /** 只取机房里三位稳定的读数，玩家可以点选任一数值，观察实际亮起的存储单元 */
    static void show(Demo demo) {
        Scene scene = demo.scene;
        scene.view(14, 6.4F, 0.6F);
        scene.angle(-8, 33);
        scene.floor(-5, 5, -2, 2);
        int stage = demo.tick * STAGES / ForgeGuide.DURATION;
        int count = demo.value(stage);
        boolean cleared = count == VALUES;
        if (cleared) {
            count = 0;
        }
        for (int bit = 0; bit < BITS; bit = bit + 1) {
            int column = 3 - 3 * bit;
            int weight = 1 << bit;
            boolean lit = (count & weight) != 0;
            var cell = Scene.state("memory_cell").setValue(MemoryBoard.FRONT, Direction.SOUTH);
            scene.block(column, 0, 0, cell.setValue(MemoryBoard.OUTPUT, lit));
            scene.wire(column, 1, lit, false, true);
            scene.lamp(column, 2, lit);
            if (lit) {
                demo.point(column, 1, 2);
            }
        }
        demo.explain(6);
        for (int value = 0; value < VALUES; value = value + 1) {
            demo.control(Integer.toString(value), value, value == count);
        }
        demo.jump(demo.label(7), 6);
        if (cleared) {
            demo.status(demo.text("复位   000", "Reset   000"));
        } else {
            demo.status(demo.text("计数   ", "Count   ") + count + "     " + Demo.binary(count).substring(1));
        }
    }
}
