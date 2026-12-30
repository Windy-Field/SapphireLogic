package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 塔盾和双齿枪共用有肘轴的机械臂，武器各自挂到手腕上转动 */
final class KnightWeapons {
    private static final int SHOULDER = 14;
    private static final int ELBOW = 9;
    private static final int STEPS = 5;
    private static final float STROKE = 1.8F;
    private static final float BOLT_WIDTH = 6;

    /** 持盾侧的护肩更厚，持枪侧给向前突刺的手臂多留一些空间 */
    static void arm(PartDefinition torso, int side) {
        Blocks arm = Blocks.layered();
        arm.box(INK, -2.8F, -2, -3, 5.6F, 13, 6);
        arm.box(BRONZE, -4.5F, -3, -5, 9, 8.5F, 10);
        arm.box(BRASS, -4.8F, 2, -5.6F, 9.6F, 1.7F, 11.2F);
        arm.box(COPPER, -3.5F, 6, -4, 7, 3, 8);
        arm.side(side, RUST, 2.5F, 8, -2.2F, 2, 4, 4.5F);
        arm.side(side, GOLD, 4.1F, 9, -1.2F, 0.85F, 2, 2.5F);
        String name = "spearArm";
        if (side > 0) {
            name = "guardArm";
        }
        PartDefinition upper = arm.attach(torso, name, side * SHOULDER, -16, 0);
        shoulder(upper, side);
        PartDefinition wrist = gauntlet(upper);
        if (side > 0) {
            shield(wrist);
        } else {
            lance(wrist);
        }
    }

    /** 护肩分三层后收，最外层盖住铰链，胸前的金边连到肩头 */
    private static void shoulder(PartDefinition upper, int side) {
        Blocks shell = Blocks.layered();
        shell.box(COPPER, -5.5F, -5.5F, -6, 11, 6, 13);
        shell.box(BRASS, -5.8F, -1.1F, -6.4F, 11.6F, 1.4F, 13.8F);
        shell.box(RUST, -4.7F, -7.2F, -5, 9.4F, 2, 11);
        shell.box(TEAL, -3, -7.7F, -4.5F, 6, 1, 9);
        shell.box(BRONZE, -3.8F, -4.6F, -6.3F, 7.6F, 3, 1);
        shell.box(SEAM, -2.7F, -3.8F, -6.6F, 5.4F, 1.3F, 1);
        for (int row = 0; row < 3; row = row + 1) {
            int distance = 5 + row;
            shell.side(side, BRONZE, distance, row * 2 - 3, -4.5F, 2, 4.5F, 10);
            shell.side(side, COPPER, distance + 0.3F, row * 2 - 3, -5, 2, 3.5F, 10);
            shell.side(side, GOLD, distance + 0.75F, row * 2 - 2.4F, -5.3F, 1, 1, 1);
        }
        if (side > 0) {
            shell.side(side, TEAL, 2, -10, -2.5F, 3, 6, 7);
            shell.side(side, BRASS, 2, -11, -1.5F, 3, 2, 5);
        }
        shell.attach(upper, "pauldron", 0, 0, 0, 0.12F, -side * 0.24F, -side * 0.21F);
    }

    /** 握把穿过四根铜指，手腕和肘部之间有一条能看见的导光槽 */
    private static PartDefinition gauntlet(PartDefinition upper) {
        Blocks guard = Blocks.layered();
        guard.box(INK, -2.65F, -1, -3, 5.3F, 11, 6);
        guard.box(OXIDE, -3.7F, 1, -4, 7.4F, 6.5F, 8);
        guard.box(BRASS, -3.9F, 1, -4.3F, 7.8F, 1.2F, 8.6F);
        guard.box(COPPER, -3.9F, 6.2F, -4.3F, 7.8F, 1.3F, 8.6F);
        guard.box(SEAM, -0.6F, 2.3F, -4.3F, 1.2F, 3.8F, 1);
        guard.box(BRONZE, -3.3F, 7.5F, -3.6F, 6.6F, 4.5F, 6.5F);
        for (int finger = 0; finger < 4; finger = finger + 1) {
            guard.box(COPPER, -3 + finger * 1.55F, 8, -4, 1.25F, 4, 2);
        }
        return guard.attach(upper, "elbow", 0, ELBOW, 0);
    }

    /** 盾脊前凸，左右两翼向后折成弧面，边缘包铜以衬出中央的蓝晶闪电 */
    private static void shield(PartDefinition wrist) {
        Blocks spine = Blocks.layered();
        spine.box(BRONZE, -1.2F, -4, -2.5F, 2.4F, 10, 6);
        spine.box(INK, -4.2F, -13, -6, 8.4F, 24, 4);
        spine.box(TEAL, -3.8F, -14, -7, 7.6F, 25, 2);
        spine.box(COPPER, -4, -15, -7.3F, 8, 2.5F, 5);
        spine.box(GOLD, -2.5F, -16.4F, -7.4F, 5, 2, 4);
        spine.box(NAVY, -3.18F, -11, -7.65F, 6.36F, 20, 1.1F);
        spine.box(BRASS, -3.5F, 10, -7, 7, 3, 4);
        spine.box(COPPER, -2, 13, -6.5F, 4, 2.8F, 3.5F);
        for (int side : new int[]{-1, 1}) {
            spine.side(side, BRASS, 3.4F, -12.7F, -7.4F, 1, 23.2F, 3);
        }
        PartDefinition shield = spine.attach(wrist, "shield", 0, 8, -4.2F);
        for (int side : new int[]{-1, 1}) {
            wing(shield, side);
        }
        lightning(shield);
    }

    /** 交替排列两段斜阶和中间一横，整道闪电共用同一块材质，受击时一起变亮 */
    private static void lightning(PartDefinition shield) {
        Blocks bolt = Blocks.layered();
        float left = -BOLT_WIDTH / 2;
        float advance = (BOLT_WIDTH - STROKE) / (STEPS - 1);
        float middle = -STROKE / 2;
        for (int step = 0; step < STEPS; step = step + 1) {
            float x = left + (STEPS - 1 - step) * advance;
            float upper = middle - (STEPS - step) * STROKE;
            float lower = middle + (step + 1) * STROKE;
            bolt.box(LIGHTNING, x, upper, 0, STROKE, STROKE, 1);
            bolt.box(LIGHTNING, x, lower, 0, STROKE, STROKE, 1);
        }
        bolt.box(LIGHTNING, left, middle, 0, BOLT_WIDTH, STROKE, 1);
        bolt.attach(shield, "bolt", 0, 0, -8.55F);
    }

    /** 盾翼上宽下窄，铆钉落在折边上，侧面能看见盾板厚度 */
    private static void wing(PartDefinition shield, int side) {
        Blocks plate = Blocks.layered();
        plate.side(side, COPPER, 0, -12.5F, 0, 6.5F, 21, 3.5F);
        plate.side(side, TEAL, 0.4F, -11.5F, -0.45F, 4.8F, 18.8F, 1);
        plate.side(side, OXIDE, 1, -10, -0.8F, 3, 15.5F, 1);
        plate.side(side, GOLD, 5.4F, -13, -0.5F, 1.5F, 21.5F, 3.8F);
        plate.side(side, BRASS, 0, -13.5F, -0.6F, 6.9F, 1.8F, 4);
        for (int y : new int[]{-9, -2, 5}) {
            plate.side(side, BRONZE, 1.2F, y, -1.2F, 2.8F, 2.8F, 1);
            plate.side(side, GOLD, 1.8F, y + 0.6F, -1.5F, 1.6F, 1.6F, 1);
        }
        for (int step = 0; step < 3; step = step + 1) {
            plate.side(side, BRASS, 0, 8 + step * 1.7F, 0, 5.8F - step * 1.8F, 2, 3);
        }
        plate.attach(shield, "wing" + side, side * 4, 0, -6.6F, 0, -side * 0.52F, 0);
    }

    /** 圆柄分两截，中间的导电铜丝绕到两根枪齿，举枪时齿尖彼此张开 */
    private static void lance(PartDefinition wrist) {
        Blocks shaft = Blocks.layered();
        shaft.box(BRONZE, -1.1F, -23, -1.1F, 2.2F, 26, 2.2F);
        shaft.box(TEAL, -1.3F, 2, -1.3F, 2.6F, 11, 2.6F);
        shaft.box(COPPER, -1.8F, 12, -1.8F, 3.6F, 3, 3.6F);
        shaft.box(BRASS, -3.8F, -22, -2.3F, 7.6F, 3.5F, 4.6F);
        shaft.box(INK, -2, -25, -2, 4, 5.2F, 4);
        shaft.box(SKY, -1.3F, -29, -1.3F, 2.6F, 8, 2.6F);
        shaft.box(ICE, -0.6F, -30, -1.7F, 1.2F, 8, 1.2F);
        shaft.box(SEAM, -0.5F, -19, -1.4F, 1, 11, 0.8F);
        for (int band : new int[]{-17, -13, -9, -4, 0, 6, 11}) {
            shaft.box(BRASS, -1.65F, band, -1.65F, 3.3F, 1.25F, 3.3F);
        }
        PartDefinition lance = shaft.attach(wrist, "lance", 0, 9.3F, -3.3F);
        for (int side : new int[]{-1, 1}) {
            Blocks point = Blocks.layered();
            point.box(COPPER, -1.25F, -9, -1.6F, 2.5F, 10, 3.2F);
            point.box(BRASS, -1.6F, -9.4F, -1.8F, 3.2F, 2, 3.6F);
            point.box(OXIDE, -1, -13, -1.4F, 2, 4, 2.8F);
            point.box(ICE, -0.6F, -16, -0.8F, 1.2F, 5, 1.6F);
            point.attach(lance, "prong" + side, side * 3.1F, -21, 0);
        }
    }
}
