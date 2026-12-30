package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

import static dev.sapphirelogic.resonance.content.handbook.ResonanceGuide.ID;

/** 以栈台的两盏引航灯和钟庭的一角演示同一种指示灯的两种用途 */
final class ClockGuide {
    static final int STEPS = 8;
    private static final int BEAT = PendulumColossus.NORMAL_BEAT;
    private static final int PHASE_TICKS = BEAT * 4;
    // 留出十六刻展示第一声钟响后落地的士兵，三波各播放一次
    private static final int WAVE_TICKS = BEAT + 16;
    static final int DURATION = WAVE_TICKS * 3;
    private static final int WAKE_START = 24;
    private static final int SWITCH_TICK = 12;
    private static final int LAMP_DELAY = 4;
    private static final int FIN_GLOW = 20;

    /** 熄灯时鳍纹比灯多亮一秒，之后再让逐光鳐回到两盏灯之间 */
    static void dock(Demo demo) {
        Scene scene = demo.scene;
        scene.view(9, 5.2F, 1.1F);
        scene.angle(-12, 24);
        for (int x = -3; x <= 3; x = x + 1) {
            for (int z = -1; z <= 1; z = z + 1) {
                scene.piece(x, -0.4F, z, 1, 0.4F, 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        boolean left = demo.step == 1 && demo.tick >= SWITCH_TICK;
        boolean right = demo.step == 2 && demo.tick >= SWITCH_TICK;
        if (demo.step == 2 && demo.tick < SWITCH_TICK) {
            left = true;
        }
        if (demo.step == 3 && demo.tick < SWITCH_TICK) {
            right = true;
        }
        boolean fading = demo.tick < SWITCH_TICK + LAMP_DELAY;
        light(scene, -2, left, left || demo.step == 2 && fading);
        light(scene, 2, right, right || demo.step == 3 && fading);
        float progress = Math.clamp((demo.age - SWITCH_TICK) / 30, 0, 1);
        float x = (float) Math.sin(demo.age * 0.09) * 0.65F;
        boolean bright = left || right;
        if (demo.step == 1) {
            x = -2 * progress;
        } else if (demo.step == 2) {
            x = -2 + 4 * progress;
        } else if (demo.step == 3) {
            int release = SWITCH_TICK + LAMP_DELAY + FIN_GLOW;
            x = 2 - 2 * Math.clamp((demo.age - release) / 28, 0, 1);
            bright = demo.tick < release;
        }
        float height = 1.75F + (float) Math.sin(demo.time * 0.12) * 0.13F;
        Specimen.animal(scene, "beacon_ray", x, height, demo.time, bright);
        choices(demo, 4);
    }

    /** 拉杆和粉线同步断电，灯的余亮单独计算 */
    private static void light(Scene scene, int x, boolean power, boolean lit) {
        scene.lever(x, 1, power);
        scene.wire(x, 0, power, false);
        scene.lamp(x, -1, lit);
    }

    /** 从钟面的时标切到脚下的落点，再看存储单元怎样把其中一击留到空拍 */
    static void court(Demo demo) {
        Scene scene = demo.scene;
        if (demo.step == 1) {
            dial(demo);
        } else if (demo.step == 3) {
            station(demo);
        } else if (demo.step == 6) {
            reinforcements(demo);
        } else if (demo.step == 7) {
            scene.view(9.4F, 6.8F, 1.65F);
            scene.floor(-3, 3, -1, 1);
            tape(demo);
        } else {
            scene.view(27, 18, 6.7F);
            scene.angle(-12, 14);
            scene.floor(-6, 6, -2, 2);
            // 巨像向前挥锤，画出拳头前方的这段地面，转动手册时也能看清小锤头的落点
            scene.floor(-2, 3, 3, 7);
            guardian(demo);
        }
        choices(demo, STEPS);
    }

    /** 用十二盏实际的蓝晶灯表示钟面，第四拍和场内的大钟一样熄灭 */
    private static void dial(Demo demo) {
        Scene scene = demo.scene;
        scene.view(12, 10, 4.3F);
        scene.angle(-6, 10);
        int beat = demo.tick / BEAT;
        int hour = beat - beat / 4 + 1;
        boolean quiet = beat % 4 == 3;
        if (quiet) {
            hour = hour - 1;
        }
        for (int index = 0; index < 12; index = index + 1) {
            double angle = Math.TAU * index / 12;
            float x = (float) Math.sin(angle) * 3.7F;
            float y = (float) Math.cos(angle) * 3.7F + 4;
            boolean lit = index == hour && !quiet;
            var lamp = Scene.state("sapphire_lamp").setValue(BlockStateProperties.LIT, lit);
            scene.block(x, y, 0, lamp);
            scene.block(x, y, -1, "minecraft:cut_copper");
            if (index == hour) {
                hand(scene, x, y);
            }
        }
        scene.block(0, 4, 0, Blocks.GOLD_BLOCK);
        demo.status(demo.text("第 ", "Beat ") + (beat % 4 + 1) + demo.text(" 拍", ""));
    }

    /** 指针末端指向正在通电的灯，间距固定，暂停时也不改变位置 */
    private static void hand(Scene scene, float x, float y) {
        var copper = Scene.state("minecraft:waxed_cut_copper");
        for (int step = 1; step < 10; step = step + 1) {
            float part = step / 10.0F;
            scene.piece(x * part, 4.4F + (y - 4) * part, 0.6F, 0.29F, 0.29F, 0.29F, copper);
        }
    }

    /** 台子在书中转向北方，左边是金座按钮，后方非门给 D 端送入一 */
    private static void station(Demo demo) {
        Scene scene = demo.scene;
        scene.view(11, 7.6F, 0.3F);
        scene.angle(-12, 43);
        scene.floor(-3, 3, -4, 4);
        int age = demo.tick;
        boolean button = age >= 10 && age < 30;
        boolean reset = age >= PHASE_TICKS;
        boolean stored = age >= 11 && !reset;
        scene.piece(-3, -0.2F, 0, 1, 0.22F, 1, Blocks.GOLD_BLOCK.defaultBlockState());
        var key = Scene.state("sapphire_button").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        scene.block(-3, 0, 0, key.setValue(BlockStateProperties.POWERED, button));
        scene.lever(3, 0, reset);
        for (int distance = 1; distance <= 2; distance = distance + 1) {
            scene.wire(-distance, 0, button, true, true);
            scene.wire(distance, 0, reset, true, true);
            scene.wire(0, distance, !reset, false, true);
        }
        // 同一根复位线绕回非门，拉杆接通后既能清空 Q，也能关掉准备灯
        for (int row = 1; row <= 3; row = row + 1) {
            scene.wire(3, row, reset, false, true);
        }
        scene.wire(1, 4, reset, true, true);
        scene.wire(2, 4, reset, true, true);
        var turn = Scene.state("sapphire_dust").setValue(SapphireWireBlock.COVERED, true);
        turn = turn.setValue(SapphireWireBlock.POWERED, reset).setValue(RedstoneWireBlock.NORTH, RedstoneSide.SIDE);
        scene.block(0, 0, 4, turn.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE));
        scene.block(3, 0, 4, turn.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE));
        var gate = Scene.state("not_gate").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        scene.block(0, 0, 3, gate.setValue(BlockStateProperties.POWERED, !reset));
        var cell = Scene.state("memory_cell").setValue(MemoryBoard.FRONT, Direction.NORTH);
        cell = cell.setValue(MemoryBoard.OUTPUT, stored);
        scene.block(0, 0, 0, cell.setValue(MemoryBoard.CLOCKED, button));
        scene.lamp(-1, 2, !reset);
        scene.lamp(0, -1, stored || reset && age < PHASE_TICKS + LAMP_DELAY);
        if (age < 30) {
            demo.point(-3, 0.35F, 0);
        } else {
            demo.point(0, 1, -1);
        }
        demo.status("CLK  " + bit(button) + "      Q  " + bit(stored) + "      RST  " + bit(reset));
    }

    /** 用与存储单元章节相同的零和一表示电平 */
    private static int bit(boolean on) {
        if (on) {
            return 1;
        }
        return 0;
    }

    /** 每个示例都按真实拍长播放，翻页暂停后由手册时间恢复 */
    private static void guardian(Demo demo) {
        Scene scene = demo.scene;
        Phase phase = Phase.SLEEP;
        float age = demo.age;
        int saved = 0;
        int locks = 0;
        int duration = BEAT;
        if (demo.step == 0) {
            if (age < WAKE_START) {
                scene.item(4, 3 + demo.drop(), 0, "minecraft:amethyst_shard", 2.4F);
                demo.point(1, 6, 2);
            } else {
                phase = Phase.WAKE;
                age = Math.min(age - WAKE_START, PendulumColossus.WAKE_TICKS);
            }
        } else if (demo.step == 2) {
            float time = age % (3 * BEAT);
            phase = Phase.CHARGE;
            age = time;
            if (time >= BEAT && time < 2 * BEAT) {
                phase = Phase.AIM;
                age = time - BEAT;
                ring(scene, -2.1F, 8 * age / BEAT, Blocks.CONCRETE.pick(DyeColor.ORANGE));
                ring(scene, 3.6F, 1.4F, Blocks.CONCRETE.pick(DyeColor.PURPLE));
                demo.point(3.6F + 3.2F * age / BEAT, 0, 0);
            } else if (time >= 2 * BEAT) {
                phase = Phase.OPEN;
                age = time - 2 * BEAT;
            }
        } else if (demo.step == 4) {
            float time = age % (BEAT + PendulumColossus.STAGGER_TICKS);
            phase = Phase.OPEN;
            age = time;
            saved = 3;
            scene.lamp(5, 0, time < BEAT);
            if (time >= BEAT) {
                phase = Phase.STALLED;
                locks = 1;
                age = time - BEAT;
            } else {
                float progress = time / BEAT;
                scene.item(5 - progress * 7, 1 + 5 * progress, 0, "sapphire", 1.1F);
            }
            demo.status(demo.text("机关回击   18", "Counter   18"));
        } else {
            duration = PendulumColossus.FAST_BEAT;
            phase = Phase.CIRCUIT;
            age = age % duration;
            scene.item(4, 2.2F + demo.drop(), 0, "minecraft:iron_sword", 2.6F);
            demo.status(demo.text("近战   15 / 20 刻", "Melee   15 / 20 ticks"));
        }
        Specimen.colossus(scene, phase, demo.time, age, duration, saved, locks);
    }

    /** 三段依次展示四人、五人和六人的队列，火花提示和第一声钟响共用该段的拍长 */
    private static void reinforcements(Demo demo) {
        Scene scene = demo.scene;
        scene.view(14, 5.7F, 0.8F);
        scene.angle(-10, 16);
        int wave = demo.tick / WAVE_TICKS;
        int count = 4 + wave;
        int time = demo.tick % WAVE_TICKS;
        int first = BEAT;
        if (wave > 0) {
            first = PendulumColossus.FAST_BEAT;
        }
        float march = Math.clamp((time - first) / 12.0F, 0, 1);
        for (int index = 0; index < count; index = index + 1) {
            float marker = index * 2 - (count - 1);
            scene.block(marker, -1, 0, Blocks.SEA_LANTERN);
            scene.block(marker, -1, -1, Blocks.SMOOTH_QUARTZ);
            scene.block(marker, -1, 1, Blocks.SMOOTH_QUARTZ);
            if (time < first) {
                demo.point(marker, 0.2F, 0);
            } else {
                Specimen.animal(scene, "clockwork_soldier", marker, 0, demo.time, march >= 1);
            }
        }
        int health = 150 - wave * 50;
        demo.status(demo.text("剩余生命   ", "Health   ") + health + demo.text("    ·    第 ", "    ·    Wave ")
                + (wave + 1) + demo.text(" 波", ""));
    }

    /** 纸带在读带机上循环，三个亮拍后留一个空拍 */
    private static void tape(Demo demo) {
        int index = demo.tick / 10 % 8;
        boolean on = index % 4 != 3;
        demo.scene.item(-1.8F, 1.1F, 0, ID + "punched_tape", 1.8F);
        demo.scene.item(1.8F, 1.1F, 0, ID + "resonant_sapphire", 1.5F);
        for (int bit = 0; bit < 8; bit = bit + 1) {
            float x = (bit - 3.5F) * 0.75F;
            var color = Blocks.POLISHED_BLACKSTONE;
            if (bit % 4 != 3) {
                color = Blocks.CONCRETE.pick(DyeColor.LIGHT_BLUE);
            }
            demo.scene.piece(x, 2.8F, 0, 0.56F, 0.56F, 0.25F, color.defaultBlockState());
            if (index == bit) {
                demo.point(x, 3.2F, 0);
            }
        }
        demo.scene.lamp(0, 0, on);
        demo.status("1110 1110    ·    10 " + demo.text("刻", "ticks"));
    }

    /** 把一圈小方块放在展示台上方，随页面视角一起转动 */
    private static void ring(Scene scene, float center, float radius, Block block) {
        for (int mark = 0; mark < 24; mark = mark + 1) {
            double angle = mark * Math.TAU / 24;
            float x = center + radius * (float) Math.cos(angle);
            float z = radius * (float) Math.sin(angle);
            scene.piece(x, 0.09F, z, 0.16F, 0.16F, 0.16F, block.defaultBlockState());
        }
    }

    /** 各按钮与稿件里的小标题一一对应 */
    private static void choices(Demo demo, int steps) {
        demo.explain(demo.step + 1);
        for (int step = 0; step < steps; step = step + 1) {
            demo.jump(demo.label(step + 1), step);
        }
    }
}
