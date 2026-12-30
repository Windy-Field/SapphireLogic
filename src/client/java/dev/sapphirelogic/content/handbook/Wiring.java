package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 演示普通粉线如何隔离红石，以及红蓝转换器怎样改变信号 */
final class Wiring {
    /** 保持拉杆打开，先直连红石灯，再用转换器把蓝晶信号转为红石信号 */
    static void neighbors(Demo demo) {
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        scene.lever(-2, 0, true);
        scene.wire(-1, 0, true, true);
        scene.wire(0, 0, true, true);
        boolean converted = demo.step == 2;
        if (converted) {
            scene.block(1, demo.drop(), 0, toRedstone(15));
            demo.point(1, 0.5F, 0);
        } else {
            var end = Scene.state("sapphire_dust").setValue(BlockStateProperties.POWERED, true);
            end = end.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
            if (demo.step == 3) {
                end = end.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE);
            }
            scene.block(1, 0, 0, end);
            demo.point(2, 1, 0);
        }
        BlockState result = Blocks.REDSTONE_WIRE.defaultBlockState();
        if (demo.step == 1 || converted) {
            result = Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, converted);
        } else if (demo.step == 3) {
            result = Blocks.HOPPER.defaultBlockState().setValue(BlockStateProperties.ENABLED, false);
        }
        scene.block(2, 0, 0, result);
        demo.explain(Math.max(1, demo.step));
        String label = result.getBlock().getName().getString();
        if (converted) {
            label = demo.text("红蓝转换器", "Signal bridge") + "    →    " + label;
        }
        demo.status(label);
        demo.jump(demo.text("红石粉", "Dust"), 0);
        demo.jump(demo.text("红石灯", "Lamp"), 1);
        demo.jump(demo.text("接入转换器", "Add bridge"), 2);
        demo.jump(demo.text("漏斗", "Hopper"), 3);
    }

    /** 红石经过两个反向安装的转换器，第二块只接收到一个二进制位 */
    static void bridges(Demo demo) {
        int[] strengths = {13, 0, 15};
        int input = strengths[demo.step];
        int bit = 0;
        if (input > 0) {
            bit = 1;
        }
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        scene.block(-2, 0, 0, redLine(input));
        var bridge = Scene.state("signal_bridge");
        var sender = bridge.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        scene.block(-1, 0, 0, sender.setValue(BlockStateProperties.POWER, input));
        scene.wire(0, 0, bit == 1, true);
        scene.block(1, 0, 0, toRedstone(bit * 15));
        scene.block(2, 0, 0, redLine(bit * 15));
        demo.point(demo.step - 1, 0.3F, 0);
        demo.status(input + "    →    " + bit + "    →    " + (bit * 15));
        for (int index = 0; index < strengths.length; index = index + 1) {
            demo.jump(demo.text("输入 ", "Input ") + strengths[index], index);
        }
    }

    /** 蓝晶端朝左，右端把转换后的强度送给红石线或红石灯 */
    private static BlockState toRedstone(int power) {
        var bridge = Scene.state("signal_bridge").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        bridge = Scene.flag(bridge, "encoding", true);
        return bridge.setValue(BlockStateProperties.POWER, power);
    }

    /** 在水平展示台上铺设一小段红石粉 */
    private static BlockState redLine(int strength) {
        var wire = Blocks.REDSTONE_WIRE.defaultBlockState().setValue(BlockStateProperties.POWER, strength);
        wire = wire.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
        return wire.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE);
    }
}
