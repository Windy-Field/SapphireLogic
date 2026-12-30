package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.wire.PostMode;
import dev.sapphirelogic.tools.wire.PostRoute;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 用两台编译码器演示 1 和 4 如何共用一排接线柱，柱身直接显示游戏里的四个位权数字 */
final class PostGuide {
    private static final int VALUE = 5;
    private static final int END = 3;
    private static final int TICKS_PER_POST = 6;

    /** 依次摆好接线柱，抽走中间的一根，再把缺口补上 */
    static void line(Demo demo) {
        Scene scene = demo.scene;
        scene.view(10, 5, 0.8F);
        scene.angle(-12, 21);
        scene.floor(-4, 4, 0, 0);
        int last = -END;
        if (demo.step == 1) {
            last = Math.min(END, -END + (int) demo.age / TICKS_PER_POST);
        } else if (demo.step >= 2) {
            last = END;
        }
        boolean gap = demo.step == 2;
        int output = 0;
        if (last == END && !gap) {
            output = VALUE;
        }
        endpoints(scene, 1, output);
        for (int column = -END; column <= last; column = column + 1) {
            if (gap && column == 0) {
                continue;
            }
            int signal = VALUE;
            if (gap && column > 0) {
                signal = 0;
            }
            post(scene, column, 0, route(column), signal);
        }
        if (demo.step == 0) {
            demo.point(-END, 2, 0);
        } else if (demo.step == 1) {
            demo.point(last, 0.9F, 0);
        } else {
            demo.point(0, 0.9F, 0);
        }
        if (gap) {
            scene.item(0, 0.65F + demo.drop(), 0, "signal_post", 0.65F);
        }
        demo.explain(Math.min(3, demo.step + 1));
        demo.status("1 + 4     →     5     →     " + output);
        demo.jump(demo.text("编码", "Encode"), 0);
        demo.jump(demo.text("接通", "Connect"), 1);
        demo.jump(demo.text("断开", "Break"), 2);
        demo.jump(demo.text("补线", "Repair"), 3);
    }

    /** 先把末端向上折，再升高一格。读数时沿线逐个标出接头 */
    static void turn(Demo demo) {
        demo.jump(demo.text("转弯", "Turn"), 0);
        demo.jump(demo.text("读数", "Read"), 1);
        demo.jump(demo.text("蓝晶", "Sapphire"), 2);
        demo.jump(demo.text("红石", "Redstone"), 3);
        demo.explain(demo.step + 1);
        if (demo.step >= 2) {
            direct(demo);
            return;
        }
        Scene scene = demo.scene;
        scene.view(10, 5, 1.1F);
        scene.angle(-18, 18);
        scene.floor(-4, 4, 0, 0);
        boolean turned = demo.step == 1 || demo.age >= 14;
        boolean linked = demo.step == 1 || demo.age >= 26;
        int output = 0;
        if (linked) {
            output = VALUE;
        }
        endpoints(scene, 2, output);
        for (int column = -END; column < END; column = column + 1) {
            post(scene, column, 0, route(column), VALUE);
        }
        PostRoute corner = PostRoute.EAST_WEST;
        if (turned) {
            corner = PostRoute.WEST_UP;
        }
        post(scene, END, 0, corner, VALUE);
        if (linked) {
            post(scene, END, 1, PostRoute.UP_DOWN, VALUE);
        }
        int target = END;
        if (demo.step == 1) {
            target = Math.min(END, -END + (int) demo.age / TICKS_PER_POST);
        }
        demo.point(target, 0.85F, 0);
        demo.status(Demo.binary(VALUE) + "    =    " + VALUE);
    }

    /** 先给左端装输入套环，右端再点两次，粉线从右边接头处接着传 */
    private static void direct(Demo demo) {
        Scene scene = demo.scene;
        scene.angle(-12, 31);
        scene.view(8.5F, 4, 0.4F);
        scene.floor(-3, 3, 0, 0);
        boolean red = demo.step == 3;
        String dust = "sapphire_dust";
        int value = 1;
        PostMode input = PostMode.BLUE_IN;
        PostMode output = PostMode.BLUE_OUT;
        if (red) {
            dust = "minecraft:redstone";
            value = 13;
            input = PostMode.RED_IN;
            output = PostMode.RED_OUT;
        }
        int signal = 0;
        PostMode receiver = PostMode.BUS;
        if (demo.age >= 17) {
            receiver = input;
        }
        if (demo.age >= 32) {
            receiver = output;
            signal = value;
        }
        int line = value;
        if (receiver == input) {
            line = 0;
        }
        var blank = Scene.state("signal_post").setValue(SignalPost.ROUTE, PostRoute.EAST_WEST);
        var left = PostMode.configure(blank, input, Direction.WEST);
        var right = PostMode.configure(blank, receiver, Direction.EAST);
        scene.block(-1, 0, 0, left.setValue(SignalPost.VALUE, line));
        scene.block(0, 0, 0, blank.setValue(SignalPost.VALUE, line));
        scene.block(1, 0, 0, right.setValue(SignalPost.VALUE, line));
        if (red) {
            redWire(scene, -3, 14);
            redWire(scene, -2, 13);
            redWire(scene, 2, signal);
            scene.block(3, 0, 0, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, signal > 0));
        } else {
            scene.lever(-3, 0, true);
            scene.wire(-2, 0, true, true);
            scene.wire(2, 0, signal > 0, true);
            scene.lamp(3, 0, signal > 0);
        }
        float cursor = -1.2F;
        if (demo.age >= 12) {
            cursor = 1.2F;
        }
        scene.item(cursor, 1.28F, 0, dust, 0.75F);
        demo.status(value + "     →     " + signal);
    }

    /** 展示相邻两格红石粉的强度差，接线柱不会额外扣掉一格 */
    private static void redWire(Scene scene, int column, int strength) {
        BlockState wire = Blocks.REDSTONE_WIRE.defaultBlockState().setValue(BlockStateProperties.POWER, strength);
        wire = wire.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
        scene.block(column, 0, 0, wire.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE));
    }

    /** 两个蓝宝石块接到左边的 1 和 4，右边用两盏灯显示相同的两位 */
    private static void endpoints(Scene scene, int height, int output) {
        scene.block(-END, 1, 0, codec(true, VALUE));
        scene.block(END, height, 0, codec(false, output));
        BlockState lamp = Scene.state("sapphire_lamp").setValue(BlockStateProperties.LIT, output > 0);
        for (int side : new int[]{-1, 1}) {
            scene.block(-END + side, 1, 0, "sapphire_block");
            scene.block(END + side, height, 0, lamp);
        }
    }

    /** 两端从下方引线，正面朝北时东西两个口的位权正好为 1 和 4 */
    private static BlockState codec(boolean encoding, int value) {
        BlockState state = Scene.state("sapphire_codec");
        state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        state = Scene.flag(state, "encoding", encoding);
        return state.setValue(BlockStateProperties.POWER, value);
    }

    /** 中间的柱子水平相接，最左和最右两根向上接入设备 */
    private static PostRoute route(int column) {
        if (column == -END) {
            return PostRoute.EAST_UP;
        }
        if (column == END) {
            return PostRoute.WEST_UP;
        }
        return PostRoute.EAST_WEST;
    }

    /** 直接选择放进世界后使用的走向和电平 */
    private static void post(Scene scene, int column, int height, PostRoute route, int value) {
        BlockState state = Scene.state("signal_post").setValue(SignalPost.ROUTE, route);
        scene.block(column, height, 0, state.setValue(SignalPost.VALUE, value));
    }
}
