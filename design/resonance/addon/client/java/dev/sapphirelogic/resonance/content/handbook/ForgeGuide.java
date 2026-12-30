package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.resonance.tools.arena.ForgeCycle;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.SafeStep;
import dev.sapphirelogic.resonance.tools.combat.ShieldAttack;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.wire.PostMode;
import dev.sapphirelogic.tools.wire.PostRoute;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 先沿着铜槽修理一段线，再用地上的裸线演示骑士冲锋和避电的过程 */
final class ForgeGuide {
    static final int STEPS = 9;
    static final int DURATION = 90;
    private static final int CABINETS = ForgeCycle.PANEL_COUNT;
    private static final int SWITCH = DURATION / CABINETS;
    private static final int START = 41;
    private static final int REPAIR = 19;
    private static final int PRESS = 12;
    private static final int RESET = 34;
    private static final int AIM = 14;
    private static final int IMPACT = 20;
    private static final int RAISE = 24;
    private static final String COPPER = "minecraft:waxed_cut_copper";
    private static final String GAP = "minecraft:waxed_chiseled_copper";
    private static final String SOCKET = "minecraft:waxed_exposed_chiseled_copper";

    /** 顶部标题、分步说明和演示共用同一步号，暂停时也可以直接切换步骤 */
    static void show(Demo demo) {
        if (demo.step == 0 || demo.step == 1) {
            service(demo);
        } else if (demo.step == 2) {
            uncover(demo);
        } else if (demo.step == 3) {
            ForgeZones.show(demo);
            return;
        } else if (demo.step == 4) {
            rotation(demo);
        } else if (demo.step == 5) {
            ForgeCounter.show(demo);
            return;
        } else {
            fight(demo);
        }
        demo.explain(demo.step + 1);
        for (int step = 0; step < STEPS; step = step + 1) {
            demo.jump(demo.label(step + 1), step);
        }
    }

    /** 敲掉绝缘盖后，铜槽里的蓝晶粉还留在原地 */
    private static void uncover(Demo demo) {
        Scene scene = demo.scene;
        scene.view(8.4F, 5.1F, 0.7F);
        scene.angle(-13, 39);
        for (int x = -3; x <= 3; x = x + 1) {
            tile(scene, x, 0, COPPER);
            tile(scene, x, -1, "minecraft:deepslate_tiles");
            tile(scene, x, 1, "minecraft:deepslate_tiles");
            boolean covered = x != 0 || demo.tick < REPAIR;
            scene.wire(x, 0, false, true, covered);
        }
        if (demo.tick >= REPAIR) {
            float y = Math.min(1.7F, (demo.age - REPAIR) * 0.12F);
            scene.item(0, y, 0, "insulating_cover");
        }
        demo.point(0, 0.3F, 0);
    }

    /** 让玩家先看清缺口和同一座柜子的蓝钮，再演示怎样断电取出门 */
    private static void service(Demo demo) {
        Scene scene = demo.scene;
        scene.view(10.2F, 7.4F, 0.95F);
        scene.angle(-20, 36);
        boolean starting = demo.step == 0;
        int press = PRESS;
        if (starting) {
            press = START;
        }
        boolean write = pressed(demo.tick, press);
        boolean reset = !starting && pressed(demo.tick, RESET);
        boolean active = demo.tick > press && (starting || demo.tick <= RESET);
        float lift = 0;
        if (!starting) {
            lift = Math.clamp((demo.age - 56) / 9, 0, 1);
            lift = lift - Math.clamp((demo.age - 76) / 9, 0, 1);
        }
        cabinet(scene, active, write, reset, lift * 1.3F);
        hood(scene, 1, demo.tick < press);
        // 指示灯嵌入地坪，避免它从正面挡住需要补粉的铜块
        boolean lit = demo.tick > press + 1 && (starting || demo.tick <= RESET + 5);
        var lamp = Scene.state("sapphire_lamp").setValue(BlockStateProperties.LIT, lit);
        scene.block(-1, -1, 3, lamp);
        scene.wire(-1, 3, active, false, true);
        if (starting && demo.tick < REPAIR) {
            float y = Math.max(0.2F, 1.9F - demo.age * 0.09F);
            scene.item(-1, y, 2, "sapphire_dust");
        } else {
            scene.wire(-1, 2, active, false, false);
        }
        if (starting && demo.tick < REPAIR + 8) {
            demo.point(-1, 0.36F, 2);
        } else if (starting || demo.tick < RESET) {
            demo.point(2, 0.86F, -1);
        } else if (demo.tick < 56) {
            demo.point(0, 0.86F, -1);
        } else {
            demo.point(-1, 0.28F + lift * 1.3F, 1);
        }
    }

    /** 高炉机柜两侧把按钮接入地下，中央把主存储单元的输出送到铜座上的与门 */
    private static void cabinet(Scene scene, boolean active, boolean write, boolean reset, float lift) {
        for (int x = -3; x <= 3; x = x + 1) {
            for (int z = -2; z <= 3; z = z + 1) {
                if (x == -1 && z == 3) {
                    continue;
                }
                var floor = Blocks.POLISHED_TUFF.defaultBlockState();
                if (x == -1 && z == 1) {
                    floor = Scene.state(SOCKET);
                } else if (x == -1 && z == 2) {
                    floor = Scene.state(GAP);
                }
                scene.block(x, -1, z, floor);
            }
        }
        button(scene, 0, DyeColor.ORANGE, reset);
        button(scene, 2, DyeColor.LIGHT_BLUE, write);
        terminals(scene, 1, write, reset, active);
        scene.block(-2, 0, 1, "sapphire_block");
        scene.wire(1, 0, active, false, true);
        var turn = Scene.state("sapphire_dust").setValue(SapphireWireBlock.COVERED, true);
        turn = turn.setValue(SapphireWireBlock.POWERED, active);
        turn = turn.setValue(RedstoneWireBlock.NORTH, RedstoneSide.SIDE);
        turn = turn.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
        scene.block(1, 0, 1, turn);
        scene.wire(0, 1, active, true, true);
        var gate = Scene.state("and_gate").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        scene.block(-1, lift, 1, gate.setValue(BlockStateProperties.POWERED, active));
    }

    /** 只压缩两次按键之间的等待时间，铜灯仍由实际机柜的轮换规则决定 */
    private static void rotation(Demo demo) {
        Scene scene = demo.scene;
        scene.view(18.6F, 7, 1.05F);
        scene.angle(-7, 21);
        scene.floor(-7, 7, -2, 1);
        ForgeCycle cycle = new ForgeCycle();
        int current = -1;
        for (int index = 0; index < CABINETS; index = index + 1) {
            int at = PRESS + index * SWITCH;
            if (demo.tick >= at) {
                cycle.start(index, at);
                current = index;
            }
        }
        for (int index = 0; index < CABINETS; index = index + 1) {
            int column = (index - 1) * 5;
            boolean down = pressed(demo.tick, PRESS + index * SWITCH);
            button(scene, column - 1, DyeColor.ORANGE, false);
            button(scene, column + 1, DyeColor.LIGHT_BLUE, down);
            terminals(scene, column, down, false, index == current);
            scene.block(column, 1, -2, COPPER);
            hood(scene, column, cycle.available(index));
            scene.wire(column, 0, index == current, false, true);
            scene.lamp(column, 1, index == current);
            if (index == current) {
                demo.point(column + 1, 0.86F, -1);
            }
        }
    }

    /** 只向下接柱身。中间是朝内场的输出，左右两个输入只读紧靠它们的按钮 */
    private static void terminals(Scene scene, int column, boolean start, boolean stop, boolean live) {
        scene.block(column, 0, -2, COPPER);
        post(scene, column - 2, Direction.EAST, PostMode.BLUE_IN, stop);
        post(scene, column, Direction.SOUTH, PostMode.BLUE_OUT, live);
        post(scene, column + 2, Direction.WEST, PostMode.BLUE_IN, start);
    }

    /** 与结构使用同一套接头属性，接通时只亮起数字一 */
    private static void post(Scene scene, int column, Direction tip, PostMode mode, boolean on) {
        var route = PostRoute.between(tip, Direction.DOWN);
        var base = Scene.state("signal_post").setValue(SignalPost.ROUTE, route);
        var state = PostMode.configure(base, mode, tip);
        if (on) {
            state = state.setValue(SignalPost.VALUE, 1);
        }
        scene.block(column, 0, -1, state);
    }

    /** 顶部铜灯标出下一次可以使用的机柜，地面蓝晶灯才表示这一路正在供电 */
    private static void hood(Scene scene, int column, boolean ready) {
        var lamp = Scene.state("minecraft:waxed_copper_bulb").setValue(BlockStateProperties.LIT, ready);
        scene.block(column - 1, 2, -1, COPPER);
        scene.block(column, 2, -1, lamp);
        scene.block(column + 1, 2, -1, COPPER);
    }

    /** 从场内看过去，复位钮在左，供电钮在右 */
    private static void button(Scene scene, int x, DyeColor color, boolean down) {
        var backing = Blocks.CONCRETE.pick(color);
        scene.block(x, 0, -2, backing);
        scene.block(x, 1, -2, backing);
        var key = Scene.state("sapphire_button").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL);
        key = key.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        scene.block(x, 0, -1, key.setValue(BlockStateProperties.POWERED, down));
    }

    /** 按钮松开后仍由存储单元保持输出 */
    private static boolean pressed(int tick, int start) {
        return tick >= start && tick < start + SapphireButton.PULSE_TICKS;
    }

    /** 取战斗区域的一个横截面，只有中间三格的绝缘盖板被揭开 */
    private static void fight(Demo demo) {
        Scene scene = demo.scene;
        scene.view(17.5F, 11.4F, 2.4F);
        scene.angle(-15, 24);
        for (int x = -5; x <= 5; x = x + 1) {
            for (int z = -4; z <= 4; z = z + 1) {
                if (x == 0) {
                    tile(scene, x, z, COPPER);
                    boolean covered = demo.step == 8 || Math.abs(z) > 1;
                    scene.wire(x, z, true, false, covered);
                } else {
                    tile(scene, x, z, "minecraft:polished_tuff");
                }
            }
        }
        if (demo.step == 6) {
            charge(demo);
        } else if (demo.step == 7) {
            shock(demo);
        } else {
            shield(demo);
        }
    }

    /** 皮革靴代表玩家，橙线出现后向侧面撤离，骑士仍沿原方向冲锋 */
    private static void charge(Demo demo) {
        Scene scene = demo.scene;
        float x = -3.8F;
        Phase phase = Phase.RECOVER;
        float age = demo.age - AIM;
        if (age >= 0 && age < CopperKnight.WARNING) {
            phase = Phase.TARGET;
            var trail = Blocks.CONCRETE.pick(DyeColor.ORANGE);
            for (int dot = 0; dot < 11; dot = dot + 1) {
                scene.piece(-3.4F + dot * 0.34F, 0.16F, 0, 0.2F, 0.2F, 0.2F, trail.defaultBlockState());
            }
        } else if (age >= CopperKnight.WARNING) {
            age = age - CopperKnight.WARNING;
            x = Math.min(0, x + age * (float) ShieldAttack.RUSH_SPEED);
            if (x < 0) {
                phase = Phase.RUSH;
            }
        }
        float side = Math.clamp((demo.age - AIM - 3) / 13, 0, 1);
        scene.item(0, 0.55F, 3.4F * side, "minecraft:leather_boots");
        boolean charged = x == 0 && age < 19;
        if (x == 0 && age > 5) {
            x = Math.min(2.1F, (age - 5) * (float) SafeStep.SPEED);
            if (x < 2.1F) {
                phase = Phase.EVADE;
            }
        }
        Specimen.knight(scene, phase, demo.time, Math.max(0, age), x, charged);
    }

    /** 骑士踏上裸线时铜甲亮起，向旁边走到脚掌完全离开导线为止 */
    private static void shock(Demo demo) {
        float age = Math.max(0, demo.age - IMPACT);
        float x = Math.min(2.1F, age * (float) SafeStep.SPEED);
        Phase phase = Phase.RECOVER;
        if (demo.age < IMPACT) {
            x = Math.max(-4, (demo.age - IMPACT) * (float) ShieldAttack.RUSH_SPEED);
            phase = Phase.RUSH;
        } else if (x < 2.1F) {
            phase = Phase.EVADE;
        }
        boolean charged = age > 0 && age < 14;
        if (demo.tick >= IMPACT) {
            demo.status(demo.text("生命  180 → 177", "Health  180 → 177"));
        }
        Specimen.knight(demo.scene, phase, demo.time, age, x, charged);
    }

    /** 红圈使用实际的盾击半径，靴子在砸盾前退出圈外 */
    private static void shield(Demo demo) {
        float age = demo.age - RAISE;
        float radius = (float) ShieldAttack.SLAM_REACH;
        Phase phase = Phase.RECOVER;
        if (age >= 0 && age < CopperKnight.LIFT_SHIELD) {
            phase = Phase.SLAM;
            var color = Blocks.CONCRETE.pick(DyeColor.RED);
            for (int mark = 0; mark < 36; mark = mark + 1) {
                double angle = mark * Math.TAU / 36;
                float east = (float) Math.cos(angle) * radius;
                float south = (float) Math.sin(angle) * radius;
                demo.scene.piece(east, 0.12F, south, 0.2F, 0.2F, 0.2F, color.defaultBlockState());
            }
        }
        float retreat = Math.clamp(age / CopperKnight.LIFT_SHIELD, 0, 1);
        demo.scene.item(2.4F + 2.6F * retreat, 0.55F, 0, "minecraft:leather_boots");
        Specimen.knight(demo.scene, phase, demo.time, Math.max(0, age), 0, false);
    }

    /** 地面齐平，便于看清盖板与断点的差别 */
    private static void tile(Scene scene, int x, int z, String name) {
        scene.piece(x, -0.4F, z, 1, 0.4F, 1, Scene.state(name));
    }
}
