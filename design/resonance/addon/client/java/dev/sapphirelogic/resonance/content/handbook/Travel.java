package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.signal.CrystalClock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static dev.sapphirelogic.resonance.content.handbook.ResonanceGuide.ID;

/** 从主世界的门芯碎片开始，分层搭出祭坛，再沿石桥找村庄 */
final class Travel {
    static final List<String> MERCHANTS = List.of("miller", "clockmaker", "field_farmer", "river_fisher", "indigo_weaver");
    private static final List<String> OFFERS = List.of("wheat", "amethyst_shard", "carrot", "cod", "white_wool");

    /** 在原来的凹槽里依次放下门芯和振荡器，再显示四次共鸣 */
    static void repair(Demo demo) {
        boolean charged = demo.step >= 2;
        altar(demo, true, demo.step > 0, true);
        if (demo.step == 0) {
            demo.scene.item(0, 0.69F, 0, ID + "core_fragment");
            demo.point(0, 1.18F, 0);
        } else if (demo.step == 1) {
            demo.point(-1, 0.85F, 0);
        } else if (charged) {
            int pulses = Math.min(4, 1 + demo.tick / 16);
            if (demo.step == 3) {
                pulses = 4;
            }
            float radius = 1.0F - pulses * 0.18F;
            for (int x : new int[]{-1, 1}) {
                for (int z : new int[]{-1, 1}) {
                    float height = 0.6F + pulses * 0.28F;
                    demo.scene.piece(x * radius, 0.08F, z * radius, 0.06F, height, 0.06F,
                            Blocks.SEA_LANTERN.defaultBlockState());
                }
            }
            demo.status(demo.text("共鸣  ", "Pulses  ") + pulses + " / 4");
        }
        demo.explain(demo.step + 1);
        for (int i = 0; i < 4; i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 用较高的镜头看清九宫格，逐步补齐火把和信号源 */
    static void home(Demo demo) {
        altar(demo, demo.step >= 1, demo.step >= 2, false);
        demo.scene.angle(-12, 54);
        int selected = demo.step + 1;
        demo.explain(selected);
        demo.status("3 × 3");
        for (int i = 0; i < 3; i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 底座和实际结构一样，四角用铜、边上用磨制深板岩 */
    private static void altar(Demo demo, boolean torches, boolean clock, boolean repair) {
        Scene scene = demo.scene;
        scene.view(7, 4.9F, 0.35F);
        scene.angle(-26, 32);
        for (int x = -1; x <= 1; x = x + 1) {
            for (int z = -1; z <= 1; z = z + 1) {
                if (x != 0 && z != 0) {
                    scene.block(x, -1, z, "minecraft:cut_copper");
                    if (torches) {
                        scene.block(x, 0, z, "sapphire_torch");
                    }
                } else if (x == 0 && z == 0) {
                    if (!repair || demo.step > 0) {
                        scene.block(x, -1, z, ID + "resonance_core");
                    }
                } else {
                    scene.block(x, -1, z, Blocks.POLISHED_DEEPSLATE);
                }
            }
        }
        if (clock) {
            var source = Scene.state("amethyst_oscillator");
            scene.block(-1, demo.drop(), 0, CrystalClock.preview(source, 4, demo.tick % 20 < 10));
        }
    }

    /** 用同一条石桥指示西侧鹿舍、回程祭坛和东侧磨坊的位置 */
    static void village(Demo demo) {
        Scene scene = demo.scene;
        scene.view(11.5F, 6.9F, 0.9F);
        scene.angle(-13, 30);
        for (int x = -4; x <= 4; x = x + 1) {
            for (int z = -2; z <= 2; z = z + 1) {
                if (Math.abs(x) < 2 && z != 0) {
                    new Channel(scene, x, -1, z, 1);
                } else {
                    scene.block(x, -1, z, Blocks.STONE_BRICKS);
                }
            }
        }
        scene.block(3, 0, -1, Blocks.OAK_PLANKS);
        scene.block(3, 1, -1, Blocks.SPRUCE_SLAB);
        var wheel = new MachinePart(scene, "water_wheel", 2, 1, -1, Direction.WEST, 2);
        wheel.spin(MachinePart.angle(demo.time, true), false);
        Specimen.animal(scene, "glimmer_hart", -3, 0, demo.time, false);
        scene.block(-3, 0, 2, ID + "resonance_core");
        for (int y = 0; y < 3; y = y + 1) {
            scene.block(3, y, 2, Blocks.STONE_BRICKS);
        }
        scene.block(3, 3, 2, Blocks.SEA_LANTERN);
        int[] east = {2, -3, -3, 3};
        int[] depth = {-1, 0, 2, 2};
        float[] high = {3, 2, 1, 4};
        demo.point(east[demo.step], high[demo.step], depth[demo.step]);
        demo.explain(demo.step + 1);
        demo.status(demo.text("西岸     ·     石桥     ·     东岸", "West bank     ·     Stone bridge     ·     East bank"));
        for (int i = 0; i < 4; i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 交易页面只绘制货物和职业衣饰，不生成实体，也没有实际交易 */
    static void market(Demo demo) {
        int seller = Math.min(MERCHANTS.size() - 1, demo.step);
        Scene scene = demo.scene;
        scene.view(7, 4, 0.7F);
        scene.floor(-2, 2, 0, 0);
        Specimen.merchant(scene, MERCHANTS.get(seller), demo.time);
        float distance = Math.min(1, demo.age / 25);
        scene.item(-2 + distance, 0.84F, 0, "minecraft:" + OFFERS.get(seller));
        if (demo.tick >= 25) {
            scene.item(1 + Math.min(1, (demo.age - 25) / 20), 0.9F, 0, "sapphire");
        }
        demo.status(demo.label(seller + 1) + demo.text("   →   蓝宝石 × 1", "   →   Sapphire × 1"));
        demo.explain(demo.step + 1);
        demo.jump(demo.text("上一位", "Previous"), Math.floorMod(seller - 1, MERCHANTS.size()));
        demo.jump(demo.text("下一位", "Next"), (seller + 1) % MERCHANTS.size());
        demo.jump(demo.text("查看补货", "Restocking"), 5);
    }
}
