package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 用实体按键、蓝晶灯和七段字形讲解下层演算室，书里的操作不会改变场地 */
final class CalculatorLesson {
    private static final String[] GLYPHS = {
            "abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg"
    };
    private static final String[] EXAMPLES = {"", "12 + 34", "12 × 23", "17 ÷ 5", "12²", "√20", "sin 30°"};
    private static final String[] ANSWERS = {"", "  46", " 276", "0302", " 144", "0404", " 050"};
    private static final BlockState ON = Scene.state("sapphire_lamp").setValue(BlockStateProperties.LIT, true);
    private static final BlockState OFF = Scene.state("sapphire_lamp");
    private static final BlockState FRAME = Scene.state("minecraft:polished_blackstone");
    private static final BlockState COPPER = Scene.state("minecraft:waxed_cut_copper");

    /** 第一步指向九宫格，后面六步分别观察算式和灯屏 */
    static void show(Demo demo) {
        if (demo.step == 0) {
            keys(demo);
        } else {
            display(demo);
        }
        demo.explain(demo.step + 1);
        for (int index = 0; index < EXAMPLES.length; index = index + 1) {
            demo.jump(demo.label(index + 1), index);
        }
    }

    /** 按顺序点一和二，按键抬起后仍保留先前的数位 */
    private static void keys(Demo demo) {
        Scene scene = demo.scene;
        scene.view(13, 8.2F, 2.12F);
        scene.angle(-8, 21);
        BlockState button = Scene.state("sapphire_button");
        button = button.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL);
        button = button.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        BlockState support = Scene.state("minecraft:dark_oak_planks");
        int selected = -2;
        if (demo.tick >= 40) {
            selected = 0;
        }
        for (int row = 0; row < 4; row = row + 1) {
            int y = 3 - row;
            int z = row * 2 - 4;
            scene.piece(0, -0.28F, z - 0.4F, 10, y + 0.28F, 2, support);
            for (int x = -4; x <= 4; x = x + 2) {
                BlockState base = COPPER;
                if ((row < 3 && Math.abs(x) <= 2) || (row == 3 && x == 0)) {
                    base = Scene.state("minecraft:polished_tuff");
                }
                if (row == 2 && x == selected) {
                    base = Scene.state("minecraft:gold_block");
                }
                scene.piece(x, y, z, 1.95F, 1, 1, base);
                boolean down = row == 2 && x == selected && demo.tick % 40 < 20 && demo.tick < 80;
                scene.block(x, y, z + 1, button.setValue(BlockStateProperties.POWERED, down));
            }
        }
        demo.point(selected, 1.78F, 0.62F);
        if (demo.tick < 40) {
            demo.status("7 8 9      /      4 5 6      /      1 2 3      →      1");
        } else {
            demo.status("1    →    2    →    12");
        }
    }

    /** 左右数码窗沿用场地的笔画顺序，分隔灯只在除法和开方时出现 */
    private static void display(Demo demo) {
        Scene scene = demo.scene;
        scene.view(32, 12, 4.4F);
        scene.angle(0, 8);
        scene.piece(0, -0.6F, -1, 31, 10.4F, 1, FRAME);
        boolean visible = demo.tick >= 32;
        String result = ANSWERS[demo.step];
        for (int index = 0; index < 4; index = index + 1) {
            int center = -12 + index * 7;
            if (index >= 2) {
                center = center + 3;
            }
            char digit = result.charAt(index);
            String glow = "";
            if (visible && digit != ' ') {
                glow = GLYPHS[digit - '0'];
            }
            drawDigit(scene, center, glow);
        }
        boolean separated = demo.step == 3 || demo.step == 5;
        lamp(scene, 0, 2, visible && separated);
        lamp(scene, 0, 6, visible && separated);
        lamp(scene, 0, 0, visible && demo.step == 6);
        String line = EXAMPLES[demo.step];
        if (visible && demo.step == 6) {
            line = line + "    =    0.50";
        } else if (visible && separated) {
            line = line + "    →    " + result.substring(0, 2) + "  :  " + result.substring(2);
        } else if (visible) {
            line = line + "    =    " + result.trim();
        }
        demo.status(line);
    }

    /** 每个数位有三横四竖，每笔三盏蓝晶指示灯 */
    private static void drawDigit(Scene scene, int center, String segments) {
        for (int index = -1; index <= 1; index = index + 1) {
            lamp(scene, center + index, 8, segments.contains("a"));
            lamp(scene, center + 2, 6 + index, segments.contains("b"));
            lamp(scene, center + 2, 2 + index, segments.contains("c"));
            lamp(scene, center + index, 0, segments.contains("d"));
            lamp(scene, center - 2, 2 + index, segments.contains("e"));
            lamp(scene, center - 2, 6 + index, segments.contains("f"));
            lamp(scene, center + index, 4, segments.contains("g"));
        }
    }

    /** 保持未点亮的灯也可见，便于对照七段窗的形状 */
    private static void lamp(Scene scene, int x, int y, boolean high) {
        BlockState state = OFF;
        if (high) {
            state = ON;
        }
        scene.block(x, y, 0, state);
    }
}
