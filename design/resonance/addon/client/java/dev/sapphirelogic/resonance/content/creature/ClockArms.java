package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 上臂绕肩轴抬起，前臂绕肘轴向前折。锤柄由右腕握住，左腕下方的钟可以自由摆动 */
final class ClockArms {
    private static final int SHOULDER = 20;
    private static final int HEIGHT = -19;
    private static final int BELL_ELBOW = 14;
    static final int HAMMER_ELBOW = 18;
    private static final float SHAFT_EXTENSION = 9.5F;
    static final float STRIKING_FACE = 14;

    /** 两臂共用骨架，握持动作和手里的器具各自独立 */
    static void build(PartDefinition root, int side) {
        String name = "hammerArm";
        if (side > 0) {
            name = "bellArm";
        }
        Blocks arm = Blocks.layered();
        arm.box(BRONZE, -4, -2, -4, 8, 14, 9);
        arm.box(INK, -3, 6, -5, 6, 9, 10);
        arm.box(BRASS, -4.8F, 6, 1, 1.8F, 7, 2);
        arm.box(BRASS, 3, 6, 1, 1.8F, 7, 2);
        arm.box(COPPER, -5.15F, 10, -4.4F, 10.3F, 2, 9);
        arm.box(RUST, -6, 11, -3.5F, 12, 6, 7);
        for (int rib = -1; rib <= 1; rib = rib + 1) {
            arm.box(COPPER, rib * 2.5F - 0.6F, 5, -5.5F, 1.2F, 6, 1.7F);
        }
        PartDefinition upper = arm.attach(root, name, side * SHOULDER, HEIGHT, 0);
        pauldron(upper, side);
        PartDefinition hand = forearm(upper, side);
        if (side > 0) {
            bell(hand);
        } else {
            piston(upper);
            hammer(hand);
        }
    }

    /** 三层肩甲由内向外逐级挑出，外壳绕向背面，露出深色的圆形肩轴 */
    private static void pauldron(PartDefinition arm, int side) {
        Blocks shell = Blocks.layered();
        shell.box(INK, -6.5F, -5, -8, 13, 11, 16);
        shell.box(OXIDE, -7, -7, -7, 14, 10, 15);
        shell.box(TEAL, -5, -9, -6, 10, 3, 12);
        shell.box(BRASS, -7.5F, 1.5F, -8.5F, 15, 1.8F, 17);
        shell.box(RUST, -6.5F, 3, -7.4F, 13, 2, 15);
        shell.side(side, BRONZE, 6, -5, -6, 4, 9, 12);
        shell.side(side, COPPER, 9, -4, -5, 1.8F, 7, 10);
        shell.side(side, INK, 10.6F, -3, -3, 1, 5, 6);
        shell.side(side, GOLD, 11.4F, -2, -2, 1, 3, 4);
        for (int row : new int[]{-5, 0, 5}) {
            shell.side(side, COPPER, 0, -9.6F, row - 1, 7, 2, 2);
            shell.side(side, GOLD, 4.5F, -10, row - 0.5F, 1.5F, 1, 1);
        }
        PartDefinition cap = shell.attach(arm, "shell", 0, 0, -0.5F, 0.13F, -side * 0.22F, -side * 0.09F);
        Blocks wheel = Blocks.layered();
        wheel.box(RUST, -4.5F, -4.5F, -1, 9, 9, 3);
        wheel.box(COPPER, -3.8F, -3.8F, -1.7F, 7.6F, 7.6F, 1);
        wheel.box(INK, -2.7F, -2.7F, -2.2F, 5.4F, 5.4F, 1);
        wheel.box(BRASS, -1.8F, -1.8F, -2.8F, 3.6F, 3.6F, 1);
        wheel.box(ICE, -1, -1, -3.2F, 2, 2, 1);
        wheel.attach(cap, "bearing", 0, -1.8F, -8, (float) (Math.PI / 4));
        Blocks guard = Blocks.layered();
        guard.side(side, TEAL, 0, -9, -2, 3, 11, 7);
        guard.side(side, COPPER, 0.5F, -10, -2.5F, 2, 10, 1);
        guard.side(side, GOLD, 0.5F, -12, -1, 2, 4, 4);
        guard.attach(cap, "wing", side * 6, -6, 3, -0.42F, 0, side * 0.4F);
    }

    /** 肘部是独立关节，前方带厚护腕和分开的铜指，侧面露出旋转轴的端盖 */
    private static PartDefinition forearm(PartDefinition arm, int side) {
        Blocks lower = Blocks.layered();
        lower.box(INK, -3.5F, 0, -3.5F, 7, 11, 7);
        lower.side(side, BRASS, 5.5F, -2.6F, -2.8F, 1.6F, 5.2F, 5.6F);
        lower.side(side, INK, 6.9F, -1.5F, -1.8F, 0.8F, 3, 3.6F);
        lower.box(TEAL, -5, 2, -5, 10, 9, 10);
        lower.box(OXIDE, -4, 3, -6.5F, 8, 6.5F, 3);
        lower.box(BRONZE, -2.8F, 4, -7, 5.6F, 5, 2);
        lower.box(COPPER, -1.9F, 4, -7.25F, 3.8F, 4.5F, 1);
        lower.box(MINT, -0.8F, 4.75F, -7.6F, 1.6F, 3, 1);
        lower.box(BRASS, -5.5F, 9.5F, -5.5F, 11, 1.8F, 11);
        lower.box(BRONZE, -4, 11, -4.8F, 8, 4, 9);
        for (int finger = -1; finger <= 1; finger = finger + 1) {
            lower.box(COPPER, finger * 2.6F - 1.15F, 11.4F, -5.5F, 2.3F, 4, 2.1F);
            lower.box(RUST, finger * 2.6F - 1.15F, 14, -5.8F, 2.3F, 1.8F, 3.2F);
        }
        lower.side(-side, OXIDE, 3, 12, -4, 2.5F, 3, 5);
        int pivot = BELL_ELBOW;
        if (side < 0) {
            pivot = HAMMER_ELBOW;
        }
        return lower.attach(arm, "elbow", 0, pivot, 0);
    }

    /** 右肘伸出时露出藏在上臂里的金属导杆，轴套跟着肘部滑动 */
    private static void piston(PartDefinition upper) {
        Blocks rod = Blocks.layered();
        rod.box(BRONZE, -3, -15, -2.8F, 6, 15, 5.6F);
        rod.box(BRASS, -2.45F, -14, -3.15F, 4.9F, 12, 0.6F);
        rod.box(TEAL, -1.7F, -13.5F, -3.4F, 3.4F, 11, 0.6F);
        rod.box(SEAM, -0.55F, -13, -3.6F, 1.1F, 10, 0.4F);
        rod.box(COPPER, -4.15F, -3.5F, -4.2F, 8.3F, 6, 8.4F);
        rod.box(OXIDE, -4.55F, -2.6F, -3.3F, 9.1F, 4.5F, 6.6F);
        rod.attach(upper, "piston", 0, HAMMER_ELBOW, 0);
    }

    /** 锤柄与前臂共用正 Y 轴。绕柄转四分之一圈，令金色端面朝下 */
    private static void hammer(PartDefinition hand) {
        Blocks handle = Blocks.layered();
        handle.box(RUST, -2, -4, -2, 4, 13 + SHAFT_EXTENSION, 4);
        handle.box(COPPER, -2.28F, 5.2F, -2.28F, 4.56F, 1.2F, 4.56F);
        handle.box(BRASS, -2.25F, 7.6F, -2.25F, 4.5F, 0.8F, 4.5F);
        handle.box(GOLD, -2.7F, 3 + SHAFT_EXTENSION, -2.7F, 5.4F, 2, 5.4F);
        handle.box(BRONZE, -2.35F, -4.8F, -2.35F, 4.7F, 1.6F, 4.7F);
        float turn = (float) (-Math.PI / 2);
        PartDefinition grip = handle.attach(hand, "hammer", 0, 13, 0, 0, turn, 0);
        Blocks hammer = Blocks.layered();
        hammer.box(TEAL, -8, 6, -6, 16, 9, 12);
        hammer.box(BRONZE, -8.5F, 14, -6.5F, 17, 1.5F, 13);
        // 平握时十字铜纹朝外，最窄的金色端面朝地面
        hammer.box(BRASS, -7.5F, 15.4F, -5.5F, 15, 0.45F, 11);
        hammer.box(INK, -6.5F, 15.8F, -4.5F, 13, 0.3F, 9);
        hammer.box(COPPER, -1, 16, -4.5F, 2, 0.35F, 9);
        hammer.box(COPPER, -6.5F, 16, -1, 13, 0.35F, 2);
        hammer.box(COBALT, -2.5F, 16.2F, -2.5F, 5, 0.4F, 5);
        hammer.box(ICE, -1.4F, 16.5F, -1.4F, 2.8F, 0.35F, 2.8F);
        hammer.box(BRASS, -8, 5, -6, 16, 2, 12);
        hammer.box(COBALT, -5, 7, -6.5F, 10, 6, 1);
        hammer.box(SKY, -3.5F, 8, -7, 7, 4, 1);
        hammer.box(ICE, -1.5F, 8, -7.6F, 3, 4, 1);
        for (int side : new int[]{-1, 1}) {
            hammer.side(side, COPPER, 5.5F, 5, -7, 2, 10, 14);
            hammer.side(side, GOLD, 6, 9, -7.5F, 1, 2, 1);
        }
        // 两片后箍包住锤背，举锤和侧身时都能看到同一颗蓝晶的另一端
        hammer.box(BRASS, -4, 7, 5.7F, 8, 6, 1.4F);
        hammer.box(TEAL, -3, 8, 6.8F, 6, 4, 1);
        hammer.box(ICE, -1, 9, 7.4F, 2, 2, 1);
        for (int side : new int[]{-1, 1}) {
            hammer.side(side, BRONZE, 7.8F, 6, -4, 2, 8, 8);
            hammer.side(side, COPPER, 9.6F, 7, -3, 1, 6, 6);
        }
        // 上端保留配重铆钉，另一端逐渐收窄，最外面的金色小锤面才是落点
        hammer.side(-1, GOLD, 10.3F, 8.6F, -1.4F, 0.8F, 2.8F, 2.8F);
        hammer.box(BRONZE, 10.5F, 7.4F, -2.6F, 2.2F, 5.2F, 5.2F);
        hammer.box(BRASS, 12.4F, 7.6F, -2.4F, 0.8F, 4.8F, 4.8F);
        hammer.box(GOLD, STRIKING_FACE - 1, 7.85F, -2.15F, 1, 4.3F, 4.3F);
        hammer.attach(grip, "head", 0, SHAFT_EXTENSION, 0);
    }

    /** 左手的钟舌独立悬挂，敲出第二拍时会在钟口内摆动 */
    private static void bell(PartDefinition hand) {
        Blocks cover = Blocks.layered();
        cover.box(BRASS, -1, 0, -1, 2, 4, 2);
        cover.box(BRONZE, -3, 3, -3, 6, 3, 6);
        cover.box(GOLD, -4.5F, 5, -4.5F, 9, 4, 9);
        cover.box(COPPER, -5.5F, 8, -5.5F, 11, 4, 11);
        cover.box(BRASS, -6.5F, 11, -6.5F, 13, 2, 13);
        cover.box(INK, -5.5F, 12.5F, -5.5F, 11, 1, 11);
        cover.box(TEAL, -2.5F, 6, -5.8F, 5, 4, 1);
        cover.box(AMBER, -1.5F, 7, -6.3F, 3, 2, 1);
        for (int side : new int[]{-1, 1}) {
            cover.side(side, BRONZE, 4, 6, -1.3F, 2.3F, 5.5F, 2.6F);
            cover.side(side, GOLD, 5.8F, 7, -0.7F, 0.85F, 4, 1.4F);
            cover.side(side, GOLD, 3.3F, 7.5F, -5.8F, 1, 4, 1);
        }
        PartDefinition joint = cover.attach(hand, "bell", 0, 12.5F, 0);
        Blocks clapper = Blocks.layered();
        clapper.box(RUST, -0.6F, 0, -0.6F, 1.2F, 4, 1.2F);
        clapper.box(LIGHT, -1.6F, 3, -1.6F, 3.2F, 2.5F, 3.2F);
        clapper.attach(joint, "clapper", 0, 10.5F, 0);
    }
}
