package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.resonance.content.engineering.CarRenderer;
import dev.sapphirelogic.resonance.content.engineering.LiftCar;
import dev.sapphirelogic.resonance.content.item.SapphireCell;
import dev.sapphirelogic.resonance.content.power.MotorUnit;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static dev.sapphirelogic.resonance.content.handbook.ResonanceGuide.ID;

/** 蓝晶信号控制机器，电池和背部铜口负责传输能量 */
final class Power {
    private static final int[] FLOORS = {0, 8, 12, 13};
    private static final int HEIGHT = 5;

    /** 从水轮发电到运走电池，最后给电动机顶部的开关通电 */
    static void electricity(Demo demo) {
        Scene scene = demo.scene;
        scene.view(9, 5.3F, 0.56F);
        scene.angle(-32, 22);
        if (demo.step < 2) {
            Waterworks.driveLine(demo, true, "sapphire_dynamo");
            if (demo.step == 0) {
                demo.point(0, 0.86F, 0);
                demo.status(demo.label(1));
            } else {
                scene.item(1 + Math.min(1, demo.age / 30), 1.57F, 0, ID + "sapphire_cell", 1.1F);
                demo.status(SapphireCell.CAPACITY + " E");
            }
        } else {
            boolean running = demo.step == 3;
            scene.floor(-2, 2, 0, 0);
            int stage = MachineBlock.IDLE;
            if (running) {
                stage = MachineBlock.FORWARD;
            }
            float angle = MachinePart.angle(demo.age, running);
            var motor = new MachinePart(scene, "sapphire_motor", -1, 0, 0, Direction.SOUTH, stage);
            var shaft = new MachinePart(scene, "drive_shaft", 0, 0, 0, Direction.EAST, stage);
            var mill = new MachinePart(scene, "stone_mill", 1, 0, 0, Direction.SOUTH, stage);
            motor.spin(angle, running);
            shaft.spin(angle, false);
            mill.spin(angle, running);
            var lever = Scene.state("sapphire_lever").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
            scene.block(-1, 1, 0, lever.setValue(BlockStateProperties.POWERED, running));
            demo.point(-1, 1.56F, 0);
            int cost = 0;
            if (running) {
                cost = MotorUnit.COST;
            }
            long remaining = SapphireCell.CAPACITY - (long) cost * demo.tick;
            demo.status(remaining + " E     ·     " + cost + " E/t");
        }
        demo.explain(demo.step + 1);
        demo.jump(demo.text("发电", "Generate"), 0);
        demo.jump(demo.text("充电", "Charge"), 1);
        demo.jump(demo.text("待机", "Idle"), 2);
        demo.jump(demo.text("启动", "Start"), 3);
    }

    /** 背面相贴时正面朝外，旋转观察即可区分铜口和蓝晶线 */
    static void network(Demo demo) {
        Scene scene = demo.scene;
        scene.view(8, 5.7F, 0.43F);
        scene.angle(-45, 32);
        scene.floor(-1, 1, -2, 2);
        if (demo.step == 0) {
            var dynamo = new MachinePart(scene, "sapphire_dynamo", 0, 0, 0, Direction.SOUTH, MachineBlock.FORWARD);
            var motor = new MachinePart(scene, "sapphire_motor", 0, 0, -1, Direction.NORTH, MachineBlock.IDLE);
            dynamo.spin(MachinePart.angle(demo.time, true), true);
            motor.spin(0, false);
            demo.point(0, 1, -0.5F);
        } else if (demo.step == 1) {
            boolean on = demo.tick < 36;
            int stage = MachineBlock.IDLE;
            if (on) {
                stage = MachineBlock.FORWARD;
            }
            var dynamo = new MachinePart(scene, "sapphire_dynamo", 0, 0, 0, Direction.SOUTH, stage);
            dynamo.spin(MachinePart.angle(demo.age, on), on);
            scene.wire(0, 1, on, false);
            scene.lamp(0, 2, demo.tick < 40);
            scene.block(1, 0, 0, Blocks.COMPARATOR.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
            demo.point(1, 0.48F, 0);
        } else {
            scene.angle(-7, 24);
            scene.item(-1, 1, 0, "copper_wire");
            scene.item(0, 1, 0, ID + "sapphire_cell");
            scene.item(1, 1, 0, ID + "sapphire_motor");
        }
        demo.status(demo.label(demo.step + 1));
        demo.explain(demo.step + 1);
        demo.jump(demo.text("背面输电", "Rear ports"), 0);
        demo.jump(demo.text("正面指示", "Front signal"), 1);
        demo.jump(demo.text("绕组材料", "Windings"), 2);
    }

    /** 四角的实际位置依次对应八、四、二、一，十三层单独显示一段行程 */
    static void lift(Demo demo) {
        int selected = demo.value(FLOORS[demo.step]);
        Scene scene = demo.scene;
        scene.view(10, 7.9F, 0.45F);
        scene.angle(-10, 53);
        station(scene, 0, selected, true);
        if (selected == 13) {
            scene.angle(-31, 17);
            scene.view(12.5F, 11, 2.55F);
            station(scene, HEIGHT, 0, false);
            int duration = LiftCar.travelTime(HEIGHT);
            int elapsed = demo.tick - 9;
            double now = LiftCar.positionAt(elapsed, duration);
            double next = LiftCar.positionAt(elapsed + 1, duration);
            float progress = (float) (now + (next - now) * (demo.age - demo.tick));
            float bottom = progress * HEIGHT;
            var car = CarRenderer.State.preview(HEIGHT + 0.5F - bottom);
            new Specimen(scene, LiftCar.ID, car, 0, bottom, 3.5F);
            demo.explain(2);
        } else {
            demo.point(0, 1.05F, 2);
            demo.explain(1);
        }
        demo.status(Demo.binary(selected) + "    →    " + demo.text("楼层 ", "Floor ") + selected);
        demo.weights(selected);
    }

    /** 机头朝南，玻璃下留出中央紫水晶，控制线只接在发车站 */
    private static void station(Scene scene, int y, int selected, boolean controls) {
        scene.block(0, y - 1, 0, Blocks.AMETHYST_BLOCK);
        for (int x = -2; x <= 2; x = x + 1) {
            for (int z = -2; z <= 2; z = z + 1) {
                if (x == 0 && z == 2) {
                    new MachinePart(scene, "resonance_lift", 0, y, 2, Direction.SOUTH, MachineBlock.IDLE);
                } else if (Math.abs(x) == 2 && Math.abs(z) == 2) {
                    scene.block(x, y, z, "minecraft:cut_copper");
                } else if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                    scene.block(x, y, z, Blocks.STONE_BRICKS);
                } else {
                    scene.block(x, y, z, Blocks.GLASS);
                }
            }
        }
        if (controls) {
            int[] x = {-2, -2, 2, 2};
            int[] z = {2, -2, -2, 2};
            for (int bit = 0; bit < x.length; bit = bit + 1) {
                boolean powered = (selected & (8 >> bit)) != 0;
                var wire = Scene.state("sapphire_dust");
                scene.block(x[bit], y + 1, z[bit], Scene.flag(wire, "powered", powered));
            }
        }
    }
}
