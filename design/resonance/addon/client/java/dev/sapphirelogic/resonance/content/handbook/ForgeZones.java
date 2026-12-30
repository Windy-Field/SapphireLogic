package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.content.logic.OrGate;
import dev.sapphirelogic.content.logic.XorGate;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 俯看入口到机柜之间的六个区，手册里的门与场内使用同一套运算规则 */
final class ForgeZones {
    private static final OrGate OR = new OrGate();
    private static final XorGate XOR = new XorGate();
    private static final int STEP_TICKS = ForgeGuide.DURATION / 3;
    private static final int SPACING = 7;

    /** 自动演示左右两个边柜和中柜，点选后保持该组电平 */
    static void show(Demo demo) {
        int preset = Math.min(3, 1 + demo.tick / STEP_TICKS);
        int choice = demo.value(preset);
        Scene scene = demo.scene;
        scene.view(24, 10.6F, 0.38F);
        scene.angle(0, 62);
        boolean left = choice == 1;
        boolean center = choice == 2;
        boolean right = choice == 3;
        boolean west = branch(scene, -1, left, center);
        boolean east = branch(scene, 1, right, center);
        trace(scene, 0, -1.6F, 0.19F, 1.15F, center);
        trace(scene, 0, -1, 0.8F, 0.19F, center);
        boolean near = XOR.evaluate(west, east);
        gate(scene, 0, 0, "xor_gate", near);
        zone(scene, 0, -1, center);
        zone(scene, 0, 1, near);
        if (choice > 0) {
            demo.point((choice - 2) * SPACING, 1.15F, -3.4F);
        }
        demo.explain(4);
        demo.control(demo.text("左柜", "Left"), 1, left);
        demo.control(demo.text("中柜", "Center"), 2, center);
        demo.control(demo.text("右柜", "Right"), 3, right);
        demo.control(demo.text("复位", "Reset"), 0, choice == 0);
        demo.jump(demo.label(5), 4);
        demo.status(demo.text("上方是机柜，下方是入口", "Panels above · Entrance below"));
    }

    /** 边柜同时点亮本侧两只或门，近端的异或门抵消相同输入，内路仍能通向中间 */
    private static boolean branch(Scene scene, int side, boolean outer, boolean center) {
        int x = SPACING * side;
        boolean inside = OR.evaluate(outer, center);
        boolean outside = OR.evaluate(outer, false);
        boolean wing = XOR.evaluate(inside, outside);
        zone(scene, x, -1, outer);
        zone(scene, x, 1, wing);
        gate(scene, x - side, -1, "or_gate", inside);
        gate(scene, x + side, -1, "or_gate", outside);
        gate(scene, x, 1, "xor_gate", wing);
        // 中柜的输入走上排，左右两路的输出在中间汇入同一扇异或门
        trace(scene, 2.8F * side, -1, 4.9F, 0.19F, center);
        trace(scene, 3.2F * side, 0, 5.4F, 0.19F, inside);
        trace(scene, x - side, 0.24F, 0.19F, 1.48F, inside);
        trace(scene, x + side, 0.24F, 0.19F, 1.48F, outside);
        trace(scene, x - side * 0.8F, 1, 0.6F, 0.19F, inside);
        trace(scene, x + side * 0.8F, 1, 0.6F, 0.19F, outside);
        trace(scene, x, -1.55F, 0.19F, 1.15F, outer);
        trace(scene, x, -1, 1.1F, 0.19F, outer);
        return inside;
    }

    /** 每块铜框代表一片场地，青色地面和亮灯表示已经通电 */
    private static void zone(Scene scene, int column, int row, boolean active) {
        float z = row * 3.25F;
        var rim = Scene.state("minecraft:waxed_cut_copper");
        var surface = Blocks.DEEPSLATE_TILES.defaultBlockState();
        if (active) {
            surface = Blocks.CONCRETE.pick(DyeColor.LIGHT_BLUE).defaultBlockState();
        }
        scene.piece(column, -0.4F, z, 6.5F, 0.4F, 3.3F, rim);
        scene.piece(column, 0, z, 6.08F, 0.08F, 2.91F, surface);
        var lamp = Scene.state("sapphire_lamp").setValue(BlockStateProperties.LIT, active);
        scene.block(column, 0.08F, z, lamp);
        if (row == 1 && column == 0) {
            trace(scene, 0, 1.1F, 0.19F, 1.3F, active);
        }
    }

    /** 按实物朝向标出两种门和各自的输出灯 */
    private static void gate(Scene scene, int x, int z, String name, boolean active) {
        var board = Scene.state(name).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        scene.block(x, -0.04F, z, board.setValue(BlockStateProperties.POWERED, active));
    }

    /** 蓝色连线显示各路信号如何从机柜传向入口 */
    private static void trace(Scene scene, float x, float z, float width, float depth, boolean active) {
        DyeColor color = DyeColor.BLUE;
        if (active) {
            color = DyeColor.LIGHT_BLUE;
        }
        var block = Blocks.CONCRETE.pick(color);
        scene.piece(x, 0.02F, z, width, 0.11F, depth, block.defaultBlockState());
    }
}
