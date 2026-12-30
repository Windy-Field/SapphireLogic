package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 在同一个五格石台上逐步引入电源、粉线和指示灯 */
final class Basics {
    private static final int CONNECTED = 1;
    private static final int ON = 2;
    private static final int[] WIRING = {ON, CONNECTED | ON, CONNECTED, CONNECTED | ON};

    /** 先给左半段通电，补线后再演示拉杆和灯的四刻余亮 */
    static void line(Demo demo) {
        Scene scene = demo.scene;
        int value = demo.value(WIRING[demo.step]);
        boolean joined = (value & CONNECTED) != 0;
        boolean on = (value & ON) != 0;
        boolean lit = on && joined;
        scene.floor(-2, 2, 0, 0);
        scene.lever(-2, 0, on);
        scene.wire(-1, 0, on, true);
        if (joined) {
            scene.wire(0, 0, lit, true);
        }
        scene.wire(1, 0, lit, true);
        scene.lamp(2, 0, lit || (joined && demo.tick < 4));
        if (!joined) {
            int note = 2;
            if (on) {
                note = 1;
            }
            demo.explain(note);
            demo.point(0, 0, 0);
        } else if (lit) {
            demo.explain(3, 4);
            demo.point(2, 1, 0);
        } else {
            int note = 6;
            if (demo.tick < 4) {
                note = 5;
            }
            demo.explain(3, note);
            demo.point(-2, 0.5F, 0);
        }
        demo.status(demo.text("蓝晶拉杆    →    蓝晶粉    →    蓝晶指示灯", "Lever    →    Dust    →    Lamp"));
        String wire = demo.text("补上蓝晶粉", "Place dust");
        if (joined) {
            wire = demo.text("拆掉中段", "Remove dust");
        }
        demo.control(wire, value ^ CONNECTED, false);
        demo.control(demo.text("拨动拉杆", "Flip lever"), value ^ ON, on);
    }

    /** 比较研磨宝石、烧炼矿石和紫水晶替代配方 */
    static void ore(Demo demo) {
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        if (demo.step == 0) {
            scene.block(-2, 0, 0, "sapphire_ore");
            scene.item(0, 0.8F, 0, "sapphire");
            demo.explain(1);
            demo.appendEdition(2, 3);
            demo.status(demo.text("蓝晶矿石   →   蓝宝石   →   蓝晶粉 × 4", "Ore   →   Sapphire   →   Dust × 4"));
        } else if (demo.step == 1) {
            scene.block(-2, 0, 0, "deepslate_sapphire_ore");
            scene.block(0, 0, 0, Blocks.FURNACE);
            demo.explain(4);
            demo.status(demo.text("精准采集   →   烧炼   →   蓝宝石", "Silk Touch   →   Smelt   →   Sapphire"));
        } else {
            scene.item(-2, 0.75F, 0, "minecraft:amethyst_shard");
            scene.item(0, 0.75F, 0, "minecraft:redstone");
            demo.explain(5);
            demo.status(demo.text("紫水晶碎片   +   红石粉   →   蓝晶粉 × 2", "Amethyst   +   Redstone   →   Dust × 2"));
        }
        String result = "sapphire_dust";
        if (demo.step == 1) {
            result = "sapphire";
        }
        scene.item(2, 0.65F + demo.drop(), 0, result);
        demo.point(2, 1.08F, 0);
        demo.jump(demo.text("制粉", "Grind"), 0);
        demo.jump(demo.text("烧炼", "Smelt"), 1);
        demo.jump(demo.text("替代配方", "Alternative"), 2);
    }

    /** 让配方的两个原料在工作台左侧沿正确方向排开 */
    static void parts(Demo demo) {
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        scene.block(0, 0, 0, Blocks.CRAFTING_TABLE);
        String result = "copper_wire";
        if (demo.step == 0) {
            scene.item(-2, 0.65F, 0, "minecraft:copper_ingot", 0.8F);
            scene.item(-1, 0.65F, 0, "minecraft:copper_ingot", 0.8F);
            demo.status(demo.text("铜锭 + 铜锭   →   精铜丝 × 4", "Copper + copper   →   Fine wire × 4"));
        } else if (demo.step == 1) {
            scene.item(-1.6F, 1.25F, 0, "sapphire_dust", 0.8F);
            scene.item(-1.6F, 0.35F, 0, "copper_wire", 0.8F);
            result = "sapphire_contact";
            demo.status(demo.text("上方蓝晶粉，下方精铜丝", "Sapphire dust above fine copper wire"));
        } else {
            scene.item(-2, 0.65F, 0, "sapphire_contact");
            scene.item(-1, 0.65F, 0, "minecraft:lever");
            result = "sapphire_lever";
            demo.explain(2);
            demo.status(demo.text("蓝晶触点 + 普通拉杆   →   蓝晶拉杆", "Contact + lever   →   Sapphire lever"));
        }
        scene.item(2, 0.6F + demo.drop(), 0, result);
        demo.point(2, 1, 0);
        demo.jump(demo.text("精铜丝", "Wire"), 0);
        demo.jump(demo.text("蓝晶触点", "Contact"), 1);
        demo.jump(demo.text("开关", "Switch"), 2);
    }

    /** 蓝晶按钮按下后持续一秒，随后自行弹起 */
    static void sources(Demo demo) {
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        boolean on = true;
        if (demo.step == 0) {
            on = demo.tick >= 12;
            scene.lever(-2, 0, on);
        } else if (demo.step == 1) {
            int held = demo.tick - 10;
            on = held >= 0 && held < SapphireButton.PULSE_TICKS;
            var button = Scene.state("sapphire_button");
            button = button.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
            scene.block(-2, 0, 0, button.setValue(BlockStateProperties.POWERED, on));
        } else {
            scene.block(-2, 0, 0, "sapphire_block");
        }
        for (int x = -1; x <= 1; x = x + 1) {
            scene.wire(x, 0, on, true);
        }
        boolean afterglow = demo.step == 1 && demo.tick >= 30 && demo.tick < 34;
        scene.lamp(2, 0, on || afterglow);
        demo.explain(demo.step + 1);
        demo.status(demo.label(demo.step + 1) + "   →   " + SignalTable.bit(on));
        demo.point(-2, 1, 0);
        for (int i = 0; i < 3; i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 控制信号先进入支撑方块，火把只点亮输出一侧 */
    static void torch(Demo demo) {
        boolean on = demo.step == 1;
        Scene scene = demo.scene;
        scene.view(7, 4.1F, 0.6F);
        scene.floor(-2, 2, 0, 0);
        scene.lever(-2, 0, on);
        scene.wire(-1, 0, on, true);
        scene.block(0, 0, 0, Blocks.STONE);
        var torch = Scene.state("sapphire_torch").setValue(BlockStateProperties.LIT, !on);
        scene.block(0, 1, 0, torch);
        scene.wire(1, 0, !on, true);
        scene.lamp(2, 0, !on);
        demo.point(0, 1.65F, 0);
        demo.explain(demo.step + 1);
        demo.status("A = " + demo.step + "    →    NOT    →    Y = " + (1 - demo.step));
        demo.jump(demo.text("关闭拉杆", "Lever off"), 0);
        demo.jump(demo.text("打开拉杆", "Lever on"), 1);
    }
}
