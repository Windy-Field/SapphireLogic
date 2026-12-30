package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.resonance.content.creature.ClockworkSoldier;
import dev.sapphirelogic.resonance.tools.plant.WildCrop;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

import static dev.sapphirelogic.resonance.content.handbook.ResonanceGuide.ID;

/** 以游戏内实际生物和作物展示栖息环境、引诱物和攻击前摇 */
final class Wildlife {
    static final List<String> ANIMALS = List.of("glimmer_hart", "copperback", "lantern_moth", "chime_ram",
            "reed_otter", "bellfinch", "reedback");
    static final List<String> ENEMIES = List.of("gale_kite", "echo_prowler", "rust_warden", "clockwork_soldier");
    private static final int[] WARNING_TICKS = {22, 16, 12, ClockworkSoldier.WINDUP};
    private static final List<String> BAIT = List.of("minecraft:amethyst_shard", "minecraft:copper_ingot",
            "minecraft:lantern", "minecraft:wheat", "minecraft:cod", ID + "dusk_bell", "minecraft:brush");
    private static final List<String> PLANTS = List.of("dusk_bell", "amber_reed", "windplume");
    private static final List<String> RESIDENTS = List.of("miller", "glimmer_hart", "lantern_moth", "copperback",
            "rust_warden", "chime_ram", "reed_otter", "echo_prowler", "glimmer_hart", "reed_otter",
            "bellfinch", "reedback", "gale_kite");

    /** 在每处地貌里放入一种实际能遇见的生物或当地植物 */
    static void biomes(Demo demo) {
        Scene scene = demo.scene;
        scene.view(8, 5, 0.8F);
        int region = demo.step;
        boolean shore = region == 6 || region == 9 || region == 11;
        boolean stone = region == 3 || region == 4 || region == 5 || region == 7 || region == 8;
        habitat(scene, shore, stone);
        if (region >= 10) {
            plant(scene, PLANTS.get(region - 10), 1, WildCrop.RIPE);
        } else if (stone) {
            scene.block(2, 0, -1, Blocks.TUFF);
            scene.block(2, 1, -1, Blocks.AMETHYST_BLOCK);
        } else if (region == 0) {
            scene.block(2, 0, -1, Blocks.BARREL);
        } else {
            scene.block(2, 0, -1, Blocks.OAK_LOG);
            scene.block(2, 1, -1, Blocks.OAK_LEAVES);
        }
        String species = RESIDENTS.get(region);
        if (region == 0) {
            Specimen.merchant(scene, species, demo.time);
        } else {
            Specimen.animal(scene, species, -0.9F, altitude(species, demo.time), demo.time, false);
        }
        demo.explain(region + 1);
        demo.status((region + 1) + " / " + RESIDENTS.size() + "     " + demo.label(region + 1));
        move(demo, region, RESIDENTS.size());
    }

    /** 从幼苗逐渐长成开花植株，采收后保留根部 */
    static void garden(Demo demo) {
        Scene scene = demo.scene;
        scene.view(7, 3.5F, 0.35F);
        String name = PLANTS.get(demo.step);
        for (int x = -2; x <= 2; x = x + 1) {
            scene.block(x, -1, 0, Blocks.GRASS_BLOCK);
        }
        int age = Math.min(WildCrop.RIPE, demo.tick / 14);
        plant(scene, name, -2, 0);
        plant(scene, name, 0, 1);
        if (demo.tick > 47) {
            age = 0;
            scene.item(2, 0.9F + (demo.age - 47) / 60, 0, ID + name, 0.78F);
        }
        plant(scene, name, 2, age);
        demo.point(0, 0.75F, 0);
        demo.explain(demo.step + 1);
        demo.status(demo.text("幼苗    →    成株    →    采收留根", "Seedling    →    Growth    →    Harvest"));
        for (int i = 0; i < PLANTS.size(); i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 只改变手册里的作物生长阶段 */
    private static void plant(Scene scene, String name, int x, int age) {
        scene.block(x, 0, 0, Scene.state(ID + name).setValue(WildCrop.AGE, age));
    }

    /** 同一个物种先展示习性，再演示互动结果 */
    static void animals(Demo demo) {
        int species = demo.step;
        String name = ANIMALS.get(species);
        Scene scene = demo.scene;
        scene.view(7, 4.8F, 0.65F);
        habitat(scene, species == 4 || species == 6, false);
        float progress = Math.min(1, demo.age / 35);
        boolean near = progress >= 0.85F;
        if (species == 0) {
            scene.wire(1, 0, true, true);
            scene.block(2, 0, 0, "sapphire_block");
        } else if (species == 1) {
            scene.block(0, 0, 0, Blocks.OAK_PRESSURE_PLATE.defaultBlockState()
                    .setValue(BlockStateProperties.POWERED, near));
            scene.lamp(1, 0, near);
        } else if (species == 5) {
            int age = 1;
            if (near) {
                age = WildCrop.RIPE;
            }
            plant(scene, "dusk_bell", 0, age);
        }
        float x = -1.7F + 1.7F * progress;
        Specimen.animal(scene, name, x, altitude(name, demo.time), demo.time, near);
        if (near && species == 4) {
            scene.item(1.5F, 0.8F, 0, "minecraft:clay_ball");
        } else if (near && species == 6) {
            scene.item(1.5F, 0.8F, 0, ID + "amber_reed");
        } else {
            scene.item(1.6F, 1.09F, 0, BAIT.get(species));
        }
        observation(demo, ANIMALS.size());
    }

    /** 以蓄力和横移展示预警时机，不在世界里施加伤害 */
    static void enemies(Demo demo) {
        int species = demo.step;
        int delay = WARNING_TICKS[species];
        Scene scene = demo.scene;
        scene.view(8, 5.1F, 0.65F);
        habitat(scene, false, true);
        float progress = Math.clamp((demo.age - delay) / 13, 0, 1);
        float x = -1.6F;
        float y = 0;
        if (species == 0) {
            x = x + progress * 3.2F;
            y = 1.7F - progress * 1.5F;
        } else if (species == 1) {
            y = 1;
            if (progress > 0 && progress < 1) {
                scene.piece(x + progress * 3, 1, 0, 0.18F, 0.22F, 0.7F, Blocks.SEA_LANTERN.defaultBlockState());
            }
        } else {
            x = -0.5F;
        }
        if (ENEMIES.get(species).equals("clockwork_soldier") && demo.tick >= 30) {
            scene.item(1.5F, 0.7F, 0, "minecraft:leather_boots");
        }
        Specimen.animal(scene, ENEMIES.get(species), x, y, demo.time, progress == 0);
        float dodge = Math.clamp((demo.age - 7) / 12, 0, 1);
        demo.point(1.5F, 0.4F, dodge);
        observation(demo, ENEMIES.size());
        demo.status(demo.label(species * 3) + "    ·    " + delay + demo.text(" 刻", " ticks"));
    }

    /** 三段一组，序号始终和生物索引对应 */
    private static void observation(Demo demo, int count) {
        int intro = demo.step * 3;
        int description = intro + 1;
        if (demo.tick >= 30) {
            description = intro + 2;
        }
        demo.explain(intro, description);
        demo.status(demo.label(intro) + "    ·    " + demo.label(intro + 2));
        move(demo, demo.step, count);
    }

    /** 各物种和群系共用左右两个书签 */
    private static void move(Demo demo, int index, int count) {
        demo.jump(demo.text("上一个", "Previous"), Math.floorMod(index - 1, count));
        demo.jump(demo.text("下一个", "Next"), (index + 1) % count);
    }

    /** 飞行生物上下浮动，陆地动物留在展示台上 */
    private static float altitude(String name, float time) {
        if (name.equals("lantern_moth") || name.equals("gale_kite") || name.equals("bellfinch")
                || name.equals("echo_prowler")) {
            return (float) (1.25 + 0.16 * Math.cos(time / 5));
        }
        return 0;
    }

    /** 把展示区域限制在五格宽的小块地形上 */
    private static void habitat(Scene scene, boolean shore, boolean rock) {
        for (int x = -2; x <= 2; x = x + 1) {
            for (int z = -1; z <= 1; z = z + 1) {
                var ground = Blocks.GRASS_BLOCK;
                if (rock) {
                    ground = Blocks.TUFF;
                }
                if (shore && z == 1) {
                    new Channel(scene, x, -1, z, 1);
                } else {
                    scene.block(x, -1, z, ground);
                }
            }
        }
    }
}
