package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 大轮、擒纵轮、摆锤和护心铜扣各有自己的转轴，运动时不会带着框架一起转 */
final class ClockParts {
    private static final int HOURS = 12;
    private static final int TEETH = 24;
    private static final int RADIUS = 31;
    private static final int HUB = -18;
    private static final float TOOTH_GAP = 0.16F;

    /** 背轮负责轮廓，胸前的小盘和摆锤负责告诉玩家下一次落锤的时刻 */
    static void assemble(PartDefinition root) {
        halo(root);
        rotor(root);
        hands(root);
        pendulum(root);
        core(root);
        shutter(root, "leftPlate", 1);
        shutter(root, "rightPlate", -1);
        for (int index = 0; index < 3; index = index + 1) {
            lock(root, index);
        }
        gear(root, "leftGear", 1);
        gear(root, "rightGear", -1);
        counterweight(root, "leftWeight", 1);
        counterweight(root, "rightWeight", -1);
    }

    /** 每两个齿之间嵌一枚蓝晶整点标记，四个正方向换成长的金色分度线 */
    private static void halo(PartDefinition root) {
        Blocks hub = Blocks.layered();
        hub.box(BRONZE, -5, -5, 0, 10, 10, 5);
        hub.box(GOLD, -3.2F, -3.2F, 3.85F, 6.4F, 6.4F, 2.4F);
        PartDefinition ring = hub.attach(root, "ring", 0, HUB, 19);
        for (int index = 0; index < TEETH; index = index + 1) {
            float angle = (float) (Math.TAU * index / TEETH);
            Blocks segment = Blocks.layered();
            segment.box(TEAL, -4.25F, -RADIUS - 1, -1.4F, 8.5F, 4.6F, 4.8F);
            segment.box(BRASS, -4, -RADIUS + 2, -1.8F, 8, 1.1F, 5.6F);
            if (index % 2 == 0) {
                segment.box(COPPER, -2.2F, -RADIUS - 3, -1.4F, 4.4F, 6.5F, 4.8F);
                segment.box(INK, -1.6F, -RADIUS - 2, -1.9F, 3.2F, 4.5F, 5.8F);
                segment.box(ICE, -0.95F, -RADIUS - 1, -2.3F, 1.9F, 2.5F, 6.6F);
                segment.box(BRONZE, -0.9F, -RADIUS + 3, 1, 1.8F, RADIUS - 7, 2);
            } else {
                segment.box(OXIDE, -1.3F, -RADIUS - 2, -0.5F, 2.6F, 3, 3);
            }
            if (index % 6 == 0) {
                segment.box(GOLD, -1, -RADIUS - 5, 0, 2, 3, 2);
            }
            segment.attach(ring, "tooth" + index, 0, 0, layer(index), angle);
        }
    }

    /** 背轴穿过大轮，外侧第二圈齿轮咬住两条下垂的铜链 */
    private static void rotor(PartDefinition root) {
        Blocks axle = Blocks.layered();
        axle.box(COPPER, -3, -3, -3, 6, 6, 11);
        axle.box(TEAL, -6, -6, 6, 12, 12, 3);
        axle.box(BRONZE, -4, -4, 8, 8, 8, 2);
        axle.box(BRASS, -2.8F, -2.8F, 9.5F, 5.6F, 5.6F, 1.4F);
        axle.box(ICE, -1.6F, -1.6F, 10.8F, 3.2F, 3.2F, 1);
        PartDefinition hub = axle.attach(root, "rotor", 0, HUB, 17);
        for (int index = 0; index < HOURS; index = index + 1) {
            float angle = (float) (Math.TAU * index / HOURS);
            Blocks cog = Blocks.layered();
            cog.box(COPPER, -3.8F, -14, 6.7F, 7.6F, 4.5F, 3);
            cog.box(BRASS, -2, -15.6F, 7.2F, 4, 3.4F, 2.2F);
            if (index % 2 == 0) {
                cog.box(TEAL, -1.5F, -11, 7.5F, 3, 7, 2);
                cog.box(INK, -0.9F, -12.6F, 9.5F, 1.8F, 1.8F, 0.8F);
            }
            cog.attach(hub, "cog" + index, 0, 0, layer(index), angle);
        }
    }

    /** 一圈白色刻线和黄铜短针围着摆轴，相邻四分之一圈代表相邻两拍 */
    private static void hands(PartDefinition root) {
        Blocks plate = Blocks.layered();
        plate.box(TEAL, -5, -4, -1, 10, 8, 2);
        plate.box(TEAL, -4, -5, -1, 8, 10, 2);
        plate.box(INK, -4.15F, -4.15F, -1.3F, 8.3F, 8.3F, 1);
        PartDefinition circle = plate.attach(root, "face", 0, -21, -14.5F);
        for (int hour = 0; hour < HOURS; hour = hour + 1) {
            Blocks mark = Blocks.layered();
            float angle = (float) (Math.TAU * hour / HOURS);
            if (hour % 3 == 0) {
                mark.box(GOLD, -0.55F, -5.4F, -1.8F, 1.1F, 2.4F, 0.7F);
            } else {
                mark.box(IVORY, -0.35F, -4.8F, -1.65F, 0.7F, 1.2F, 0.7F);
            }
            mark.attach(circle, "hour" + hour, 0, 0, 0, angle);
        }
        Blocks pointer = Blocks.layered();
        pointer.box(LIGHT, -0.4F, -4, -0.4F, 0.8F, 5.5F, 0.8F);
        pointer.box(COPPER, -0.9F, -0.9F, -0.6F, 1.8F, 1.8F, 1.2F);
        pointer.attach(root, "pointer", 0, -21, -17);
    }

    /** 前景的双杆摆锤始终露在铜甲外，亮色晶石的摆幅从地面也能看清 */
    private static void pendulum(PartDefinition root) {
        Blocks swing = Blocks.layered();
        swing.box(BRONZE, -1.8F, -1.5F, -1, 3.6F, 3, 2);
        swing.box(GOLD, -1, -1, -1.35F, 2, 2, 1);
        for (int side : new int[]{-1, 1}) {
            swing.side(side, BRASS, 0.4F, 0.7F, -0.45F, 0.85F, 17, 1.1F);
        }
        swing.box(COPPER, -2.2F, 12, -1, 4.4F, 2, 2.2F);
        swing.box(BRONZE, -4.1F, 14.5F, -1, 8.2F, 6, 2.2F);
        swing.box(BRASS, -3, 13, -1.3F, 6, 9, 2.8F);
        swing.box(COBALT, -3.1F, 15, -1.8F, 6.2F, 5, 3.6F);
        swing.box(SKY, -2, 14, -2.2F, 4, 7, 4.4F);
        swing.box(ICE, -0.9F, 14.8F, -2.65F, 1.8F, 4, 1);
        swing.box(GOLD, -1, 22, -0.6F, 2, 1.7F, 1.4F);
        swing.attach(root, "pendulum", 0, -17, -17);
    }

    /** 铜甲向左右滑开，背后的两枚小齿轮和中间的发光核心才会完全露出 */
    private static void shutter(PartDefinition root, String name, int side) {
        Blocks panel = Blocks.layered();
        panel.side(side, OXIDE, 0, 0, 0, 8, 14, 2);
        panel.side(side, TEAL, 1, 2, -0.4F, 5, 9.84F, 1);
        panel.side(side, COPPER, 0, 0, -0.7F, 1, 14, 1);
        panel.side(side, BRASS, 0, 1, -0.8F, 7, 1.2F, 1);
        panel.side(side, GOLD, 0, 12, -0.7F, 7, 1, 1);
        panel.side(side, MINT, 6, 3, -0.9F, 1, 4.83F, 1);
        panel.side(side, BRONZE, 6.4F, 2, 0, 2, 11, 4);
        panel.side(side, BRASS, 7.2F, 4, -0.15F, 1, 6, 2);
        panel.attach(root, name, side * 1.5F, -15, -12);
    }

    /** 核心在摆锤后侧，开甲后正好露在两轮之间 */
    private static void core(PartDefinition root) {
        Blocks gem = Blocks.layered();
        gem.box(COBALT, -4, -5, -2, 8, 10, 4);
        gem.box(SKY, -3, -6, -2.4F, 6, 12, 4.8F);
        gem.box(ICE, -1.6F, -4, -2.9F, 3.2F, 8, 1.8F);
        gem.attach(root, "core", 0, -8, -6.26F);
    }

    /** 三道铜扣依次退入甲片，打掉的扣子不会在下一小节长回来 */
    private static void lock(PartDefinition root, int index) {
        Blocks clasp = Blocks.layered();
        for (int side : new int[]{-1, 1}) {
            clasp.side(side, BRONZE, 2, -1.35F, -0.5F, 5, 2.7F, 4.1F);
            clasp.side(side, BRASS, 2.5F, -0.9F, -0.8F, 4, 1.8F, 1);
            clasp.side(side, AMBER, 5, -0.7F, -1, 1, 1.4F, 1);
        }
        clasp.attach(root, "lock" + index, 0, -11.5F + index * 3.5F, -13.3F);
    }

    /** 两枚擒纵轮反向转动，每转过一个齿，摆锤正好到达另一端 */
    private static void gear(PartDefinition root, String name, int side) {
        Blocks hub = Blocks.layered();
        hub.box(RUST, -2, -2, -0.7F, 4, 4, 1.4F);
        hub.box(GOLD, -1, -1, -1.1F, 2, 2, 1.4F);
        PartDefinition wheel = hub.attach(root, name, side * 6.1F, -8, -7.5F);
        for (int index = 0; index < HOURS; index = index + 1) {
            float turn = (float) (Math.TAU * index / HOURS);
            Blocks tooth = Blocks.layered();
            tooth.box(COPPER, -1, -5.15F, -0.55F, 2, 2, 1.1F);
            tooth.box(BRASS, -0.7F, -5.75F, -0.4F, 1.4F, 1.1F, 0.8F);
            if (index % 3 == 0) {
                tooth.box(BRONZE, -0.55F, -4, -0.5F, 1.1F, 3, 1);
            }
            tooth.attach(wheel, "tooth" + index, 0, 0, layer(index), turn);
        }
    }

    /** 相邻的轮齿在根部相交，交错装在前后两层，避免转动时交替露出两种纹理 */
    private static float layer(int index) {
        if (index % 2 == 0) {
            return TOOTH_GAP;
        }
        return 0;
    }

    /** 两根重锤吊在大轮下方，一升一降，铜环交替换向形成链节 */
    private static void counterweight(PartDefinition root, String name, int side) {
        Blocks weight = Blocks.layered();
        for (int index = 0; index < 8; index = index + 1) {
            float top = index * 2.1F;
            if (index % 2 == 0) {
                weight.box(BRONZE, -0.85F, top, -0.4F, 1.7F, 2.6F, 0.8F);
            } else {
                weight.box(BRASS, -0.4F, top, -0.85F, 0.8F, 2.6F, 1.7F);
            }
        }
        weight.box(COPPER, -1.8F, 16, -1.8F, 3.6F, 9, 3.6F);
        weight.box(BRASS, -2.3F, 17, -2.3F, 4.6F, 1.5F, 4.6F);
        weight.box(BRASS, -2.3F, 23, -2.3F, 4.6F, 1.5F, 4.6F);
        weight.attach(root, name, side * 30, -13, 20);
    }
}
