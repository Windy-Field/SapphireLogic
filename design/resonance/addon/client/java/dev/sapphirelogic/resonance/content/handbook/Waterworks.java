package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.resonance.content.engineering.StoneMill;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

import static dev.sapphirelogic.resonance.content.handbook.ResonanceGuide.ID;

/** 先沿水道接上轴和磨盘，随后查看投料、取料和闸门动作 */
final class Waterworks {
    private static final List<String> MILL_TAGS = List.of("grain", "sapphire", "cobblestone", "gravel", "reeds");
    private static final List<String> INPUTS = List.of("minecraft:wheat", "sapphire",
            "minecraft:cobblestone", "minecraft:gravel", ID + "amber_reed");

    /** 大水轮和小水轮采用各自真实的轮面尺寸 */
    static void drive(Demo demo) {
        Scene scene = demo.scene;
        if (demo.step == 1) {
            scene.view(22, 16.5F, 0.65F);
            scene.angle(-52, 16);
            var wheel = new MachinePart(scene, "mill_wheel", 0, 0, 0, Direction.EAST, MachineBlock.FORWARD);
            wheel.spin(MachinePart.angle(demo.time, true), false);
            for (int side = -1; side <= 1; side = side + 1) {
                new Channel(scene, side, -6.35F, 0, 15);
            }
            demo.point(0, 5, -4);
            demo.status("13 × 13 × 3");
        } else {
            boolean moving = demo.step == 0;
            scene.view(10, 5.6F, 0.45F);
            scene.angle(-39, 21);
            driveLine(demo, moving, StoneMill.ID);
            if (!moving) {
                scene.block(-2, -1, 1, Blocks.COBBLESTONE);
                demo.point(-2, 0, 1);
            }
            demo.status("3 × 3   ·   " + demo.label(demo.step + 1));
        }
        demo.explain(demo.step + 1);
        demo.jump(demo.text("小水轮", "Water wheel"), 0);
        demo.jump(demo.text("大水轮", "Mill wheel"), 1);
        demo.jump(demo.text("停转", "Stop"), 2);
    }

    /** 水轮正对轴头，磨坊和发电机用侧面的轴承连接 */
    static void driveLine(Demo demo, boolean moving, String machine) {
        Scene scene = demo.scene;
        float degrees = MachinePart.angle(demo.time, moving);
        int stage = MachineBlock.IDLE;
        if (moving) {
            stage = MachineBlock.FORWARD;
            new Channel(scene, -2, -1.42F, 0, 5);
        }
        scene.floor(-1, 2, 0, 0);
        var wheel = new MachinePart(scene, "water_wheel", -2, 0, 0, Direction.EAST, stage);
        wheel.spin(degrees, false);
        for (int x = -1; x <= 0; x = x + 1) {
            var shaft = new MachinePart(scene, "drive_shaft", x, 0, 0, Direction.EAST, stage);
            shaft.spin(degrees, false);
        }
        var device = new MachinePart(scene, machine, 1, 0, 0, Direction.SOUTH, stage);
        device.spin(degrees, moving);
    }

    /** 产量和时长读取磨坊的加工表，漏斗从上方投料、下方取货 */
    static void grind(Demo demo) {
        int index = demo.step;
        String tag = "mill/" + MILL_TAGS.get(index);
        var recipe = MachinePart.recipe(StoneMill.ID, tag);
        Scene scene = demo.scene;
        scene.view(9, 5.6F, 0.63F);
        scene.angle(-22, 19);
        float degrees = MachinePart.angle(demo.time, true);
        var wheel = new MachinePart(scene, "water_wheel", -2, 0, 0, Direction.EAST, MachineBlock.FORWARD);
        var shaft = new MachinePart(scene, "drive_shaft", -1, 0, 0, Direction.EAST, MachineBlock.FORWARD);
        var mill = new MachinePart(scene, StoneMill.ID, 0, 0, 0, Direction.SOUTH, MachineBlock.FORWARD);
        wheel.spin(degrees, false);
        shaft.spin(degrees, false);
        new Channel(scene, -2, -1.42F, 0, 4);
        scene.block(0, 1, 0, Blocks.HOPPER);
        scene.block(0, -1, 0, Blocks.HOPPER);
        int progress = Math.clamp(demo.tick - 12, 0, recipe.ticks());
        boolean complete = progress == recipe.ticks();
        mill.spin(degrees, !complete && progress > 0);
        String input = INPUTS.get(index);
        if (demo.tick < 13) {
            scene.item(0, 2.58F - demo.age / 12, 0, input, 0.78F);
        } else {
            scene.item(0, 1.33F, 0.68F, input, 0.66F);
        }
        if (complete) {
            float offset = Math.min(1, (demo.age - 12 - recipe.ticks()) / 12);
            scene.item(offset, -1.31F, 0, recipe.output().toString(), 0.74F);
        }
        int note = 1;
        if (index == 0 && demo.tick >= 64) {
            note = 2;
            scene.block(2, -1, 0, Blocks.SMOKER.defaultBlockState().setValue(BlockStateProperties.LIT, true));
            scene.item(2, 0.72F, 0, "minecraft:bread");
        } else if (index == 1) {
            note = 3;
        }
        demo.explain(note);
        String result = MachinePart.itemName(recipe.output().toString());
        demo.status(progress + " / " + recipe.ticks() + demo.text(" 刻    →    ", " ticks    →    ") + result + " × " + recipe.count());
        for (int slot = 0; slot < INPUTS.size(); slot = slot + 1) {
            demo.jump(MachinePart.itemName(INPUTS.get(slot)), slot);
        }
    }

    /** 闸板移动和过水范围共用同一个进度，挡住闸口时自动重新抬起 */
    static void sluice(Demo demo) {
        Scene scene = demo.scene;
        scene.view(8.5F, 5.7F, 1.29F);
        scene.angle(-24, 21);
        scene.floor(-2, 2, -1, 1);
        for (int side : new int[]{-1, 1}) {
            for (int y = 0; y <= 2; y = y + 1) {
                scene.block(side * 2, y, 0, Blocks.STONE_BRICKS);
            }
            scene.block(side, 2, 0, Blocks.STONE_BRICKS);
        }
        float lift = Math.min(1, demo.age / 24);
        if (demo.step == 1) {
            lift = 1 - lift;
        } else if (demo.step == 2) {
            scene.block(0, 3, 0, Blocks.REDSTONE_BLOCK);
        } else if (demo.step == 3) {
            scene.block(0, 0, 0, Blocks.COBBLESTONE);
            lift = Math.min(1, 0.58F + Math.abs(demo.age - 12) / 29);
        }
        var gate = new MachinePart(scene, "sluice_gate", 0, 2, 0, Direction.SOUTH, MachineBlock.IDLE);
        gate.slide(lift);
        for (int x = -1; x <= 1; x = x + 1) {
            if (lift > 0.46F && (x != 0 || demo.step != 3)) {
                new Channel(scene, x, 0, 0, 3);
            } else {
                new Channel(scene, x, 0, -1, 1);
            }
        }
        demo.explain(demo.step + 1);
        demo.status(demo.label(demo.step + 1) + "    ·    " + Math.round(lift * 100) + "%");
        demo.jump(demo.text("开闸", "Open"), 0);
        demo.jump(demo.text("关闸", "Close"), 1);
        demo.jump(demo.text("通电", "Signal"), 2);
        demo.jump(demo.text("阻挡", "Blocked"), 3);
    }
}
