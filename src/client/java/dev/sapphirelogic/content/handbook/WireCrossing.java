package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WireRoute;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 用同一格线路演示两层的接头、十字交叉、双拐角和逐层拆卸 */
final class WireCrossing {
    private static final int FIRST = 20;
    private static final int SECOND = 48;
    private static final int LOWER = 1;
    private static final int UPPER = 2;

    /** 两只拉杆各控制一层。手动切换开关时沿用原来的线路形状 */
    static void show(Demo demo) {
        Scene scene = demo.scene;
        scene.view(6.4F, 5.9F, 0.16F);
        scene.angle(-8, 62);
        scene.floor(-2, 2, -2, 2);
        boolean bend = demo.step == 2;
        boolean red = demo.step == 3;
        int preset = LOWER;
        if (demo.tick >= FIRST) {
            preset = UPPER;
        }
        if (demo.tick >= SECOND) {
            preset = LOWER | UPPER;
        }
        int choice = demo.value(preset);
        boolean lower = (choice & LOWER) != 0;
        boolean upper = (choice & UPPER) != 0;
        if (demo.step == 0 || demo.step == 4) {
            layers(demo);
        } else {
            live(scene, bend, red, lower, upper);
            String name = demo.text("上层", "Top");
            if (red) {
                name = demo.text("红石", "Redstone");
            }
            String base = demo.text("下层", "Base") + " " + SignalTable.bit(lower);
            String top = name + " " + SignalTable.bit(upper);
            demo.status(base + "      " + top);
            demo.control(demo.text("下层", "Base"), choice ^ LOWER, lower);
            demo.control(name, choice ^ UPPER, upper);
        }
        demo.explain(demo.step + 1);
        demo.jump(demo.text("十字", "Cross"), 1);
        demo.jump(demo.text("拐角", "Bends"), 2);
        demo.jump(demo.text("红石粉", "Red dust"), 3);
    }

    /** 还原真实方块的两层状态，转弯时同时换到对应的两盏灯 */
    private static void live(Scene scene, boolean bend, boolean red, boolean lower, boolean upper) {
        WireRoute route = WireRoute.EAST_WEST;
        if (bend) {
            route = WireRoute.SOUTH_WEST;
        }
        CrossingBlock.Surface surface = CrossingBlock.Surface.SAPPHIRE;
        if (red) {
            surface = CrossingBlock.Surface.REDSTONE;
        }
        BlockState crossing = CrossingBlock.state(route, surface);
        crossing = crossing.setValue(SapphireWireBlock.POWERED, lower);
        if (upper) {
            int strength = 15;
            if (red) {
                strength = 14;
            }
            crossing = crossing.setValue(CrossingBlock.POWER, strength);
        }
        scene.block(0, 0, 0, crossing);
        scene.lever(-2, 0, lower);
        scene.wire(-1, 0, lower, true);
        if (red) {
            redstone(scene, upper);
            scene.wire(1, 0, lower, true);
            scene.lamp(2, 0, lower);
            return;
        }
        scene.lever(0, -2, upper);
        scene.wire(0, -1, upper, false);
        boolean east = lower;
        boolean south = upper;
        if (bend) {
            east = upper;
            south = lower;
        }
        scene.wire(1, 0, east, true);
        scene.wire(0, 1, south, false);
        scene.lamp(2, 0, east);
        scene.lamp(0, 2, south);
    }

    /** 红石上层由原版拉杆驱动，红石灯不读取下层的蓝晶电平 */
    private static void redstone(Scene scene, boolean on) {
        BlockState lever = Blocks.LEVER.defaultBlockState();
        lever = lever.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        scene.block(0, 0, -2, lever.setValue(BlockStateProperties.POWERED, on));
        BlockState line = Blocks.REDSTONE_WIRE.defaultBlockState();
        line = line.setValue(RedstoneWireBlock.NORTH, RedstoneSide.SIDE);
        line = line.setValue(RedstoneWireBlock.SOUTH, RedstoneSide.SIDE);
        BlockState input = line;
        BlockState output = line;
        if (on) {
            input = line.setValue(BlockStateProperties.POWER, 15);
            output = line.setValue(BlockStateProperties.POWER, 13);
        }
        scene.block(0, 0, -1, input);
        scene.block(0, 0, 1, output);
        scene.block(0, 0, 2, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, on));
    }

    /** 安装和拆除按相反顺序播放，取走上层时盖板依然固定下层走向 */
    private static void layers(Demo demo) {
        int count = 1;
        if (demo.tick >= FIRST) {
            count = 2;
        }
        if (demo.tick >= SECOND) {
            count = 3;
        }
        boolean remove = demo.step == 4;
        if (remove) {
            count = 4 - count;
        }
        Scene scene = demo.scene;
        scene.lever(-2, 0, false);
        scene.lamp(2, 0, false);
        scene.wire(-1, 0, false, true);
        scene.wire(1, 0, false, true);
        if (count == 3) {
            scene.block(0, 0, 0, CrossingBlock.state(WireRoute.EAST_WEST, CrossingBlock.Surface.SAPPHIRE));
            scene.wire(0, -1, false, false);
            scene.wire(0, 1, false, false);
            demo.status(demo.text("上层蓝晶粉", "Upper sapphire dust"));
        } else if (count == 2) {
            scene.wire(0, 0, false, true, true);
            demo.status(demo.text("绝缘盖板", "Insulating cover"));
        } else {
            scene.wire(0, 0, false, true);
            demo.status(demo.text("下层蓝晶粉", "Lower sapphire dust"));
        }
        demo.point(0, 0.23F, 0);
    }
}
