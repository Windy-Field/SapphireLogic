package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 钟摆巨像的承重框架、面具和两条不同用途的机械臂。坐标以模型像素为单位，地面在 24 */
final class PendulumFrame {

    /** 铜锤在右手，钟罩在左手。摆锤沿机身正中的空槽运动 */
    static ModelPart build() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // 把上半身和脚座分开，停摆时机身向前倒，脚仍然留在地面
        PartDefinition engine = Blocks.layered().attach(root, "engine", 0, 0, 0);
        chassis(engine);
        face(engine);
        for (int side : new int[]{-1, 1}) {
            foot(root, side);
            ClockArms.build(engine, side);
        }
        ClockParts.assemble(engine);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 前胸向外拱起，侧边分成三层包肋。正面两块甲片的后方留给钟芯和齿轮 */
    private static void chassis(PartDefinition root) {
        Blocks body = Blocks.layered();
        body.box(INK, -10, -22, 0, 20, 24, 8);
        body.box(BRONZE, -12, -26, -6, 24, 10, 8);
        body.box(OXIDE, -11, -28, -6, 22, 4, 10);
        body.box(TEAL, -9, -27, -11, 18, 10, 6);
        body.box(BRONZE, -11, 1, -7, 22, 7, 10);
        body.box(INK, -9, 0, -10, 18, 5, 5);
        body.box(COPPER, -10, 4, -10, 20, 2, 12);
        body.box(TEAL, -8, 5.15F, -10.5F, 16, 4, 6);
        body.box(BRASS, -4, 3, -11.5F, 8, 4, 2);
        body.box(INK, -2, 4, -12, 4, 2, 1);
        for (int side : new int[]{-1, 1}) {
            body.side(side, BRONZE, 8, -21, -6, 5, 22, 10);
            body.side(side, OXIDE, 8, -6, -8, 5, 11, 13);
            body.side(side, RUST, 8, 0, 4, 4, 7, 7);
            body.side(side, BRONZE, 11, -22, -4, 10, 7, 10);
            body.side(side, GOLD, 6, -16, -1, 1, 16, 2);
            ribs(root, side);
            collar(root, side);
        }
        body.attach(root, "body", 0, 0, 0);
        back(root);
    }

    /** 胸前的领甲向两边后掠，最靠近正中的两枚铜铆钉压在摆轴外 */
    private static void collar(PartDefinition root, int side) {
        Blocks plate = Blocks.layered();
        plate.side(side, BRONZE, 0, -2, -2, 13, 7, 6);
        plate.side(side, OXIDE, 0, -2.8F, -3, 12, 5.5F, 6);
        plate.side(side, BRASS, 0, 2, -3.35F, 12, 1.2F, 1.2F);
        plate.side(side, COPPER, 1, -2.7F, -3.6F, 3, 6, 1.2F);
        plate.side(side, GOLD, 1.6F, -1, -4.2F, 1.8F, 2, 1);
        plate.side(side, INK, 6, -1, -3.6F, 5, 1.5F, 1);
        plate.side(side, ICE, 6.7F, -0.6F, -3.9F, 3.6F, 0.65F, 0.8F);
        plate.attach(root, "collar" + side, side * 3.5F, -21, -12, -0.15F, -side * 0.6F, -side * 0.25F);
    }

    /** 铜肋分三层环抱机芯，侧面能从接缝看见内部的金属连杆 */
    private static void ribs(PartDefinition root, int side) {
        Blocks ribs = Blocks.layered();
        ribs.side(side, INK, 0, 0, -4, 4, 17, 12);
        ribs.side(side, COPPER, 3.6F, -1, 0, 1.8F, 18, 3);
        ribs.side(side, BRASS, 3.5F, -1, 5, 1.5F, 18, 1.5F);
        for (int index = 0; index < 3; index = index + 1) {
            int top = index * 5;
            ribs.side(side, TEAL, 0, top, -7 + index, 6, 3.8F, 15);
            ribs.side(side, RUST, 5.8F, top, -5 + index, 1, 3, 12);
            ribs.side(side, BRASS, 1, top + 3, -7.3F + index, 5, 0.9F, 13);
        }
        ribs.attach(root, "ribs" + side, side * 8.3F, -16.5F, -0.7F, 0.08F, -side * 0.22F, side * 0.05F);
    }

    /** 两只铜筒沿背架纵梁固定，传动轴从中间穿到背轮 */
    private static void back(PartDefinition root) {
        Blocks back = Blocks.layered();
        back.box(TEAL, -8, -16, -2, 16, 22, 9);
        back.box(INK, -5, -14, 5, 10, 18, 4);
        back.box(COPPER, -3, -15, 6, 6, 21, 4);
        for (int side : new int[]{-1, 1}) {
            back.side(side, RUST, 6, -17, 1, 7, 20, 8);
            back.side(side, OXIDE, 7, -18, 2, 5, 22, 8);
            back.side(side, BRASS, 8.5F, -14, 9.8F, 2, 14, 1);
            for (int band : new int[]{-17, -8, 1}) {
                back.side(side, BRONZE, 5.5F, band, 1, 8, 2, 10);
                back.side(side, COPPER, 6, band, 10, 7, 2, 2);
            }
            back.side(side, TEAL, 9, -22, 3, 5, 5, 6);
            back.side(side, GOLD, 9, -21, 9, 5, 1, 1);
            back.side(side, BRASS, 7, -23, 4, 4, 3, 4);
        }
        back.box(BRONZE, -4, -17, 4, 8, 8, 9);
        back.attach(root, "back", 0, -5.18F, 6);
    }

    /** 双脚向外错开，靠锤一侧踩在前面，脚尖、膝轴和小腿在不同深度 */
    private static void foot(PartDefinition root, int side) {
        Blocks leg = Blocks.layered();
        leg.box(INK, -3.8F, 3, -3.8F, 7.6F, 17, 8);
        leg.box(BRONZE, -5, 5, -5, 10, 6, 11);
        leg.box(OXIDE, -6, 9, -7, 12, 8, 13);
        leg.box(TEAL, -4, 10, -9, 8, 6, 5);
        leg.box(COPPER, -4, 8, -9.8F, 8, 5, 3);
        leg.box(BRONZE, -2.8F, 8.5F, -10.5F, 5.6F, 4, 1.5F);
        leg.box(GOLD, -1.6F, 9.2F, -11, 3.2F, 2.6F, 1);
        leg.box(BRASS, -5.5F, 15, -7.5F, 11, 1, 13);
        leg.box(BRONZE, -6, 17, -6, 12, 6, 14);
        leg.box(TEAL, -6.5F, 17, -10, 13, 5, 13);
        leg.box(INK, -7, 22, -10.5F, 14, 2, 17);
        leg.box(BRASS, -7, 21, -10.5F, 14, 1, 17);
        leg.side(side, COPPER, 5.6F, 10, -3, 2, 5, 6);
        leg.side(side, INK, 7, 11, -2, 1.1F, 3, 4);
        for (int toe = -1; toe <= 1; toe = toe + 1) {
            float front = -13 + Math.abs(toe);
            leg.box(OXIDE, toe * 4.5F - 2, 19, front, 4, 4, 5);
            leg.box(COPPER, toe * 4.5F - 2, 22, front - 0.3F, 4, 1.8F, 4);
        }
        leg.attach(root, "foot" + side, side * 9, 0, side * 3, 0, -side * 0.22F, 0);
    }

    /** 下压的盔檐遮住眼窝上沿，双眼退进面具深处，鼻梁与下颌向前突出 */
    private static void face(PartDefinition root) {
        Blocks helmet = Blocks.layered();
        helmet.box(INK, -8, -9, -6, 16, 12, 14);
        helmet.box(TEAL, -8, -11, -5, 16, 4, 15);
        helmet.box(OXIDE, -6, -13, -3, 12, 3, 11);
        helmet.box(COPPER, -4, -14, -2, 8, 2, 8);
        helmet.box(EYE, -7.5F, -7, -8, 15, 6.5F, 3);
        helmet.box(BRONZE, -5, -1, -8.5F, 10, 5, 6);
        helmet.box(COPPER, -1.4F, -9, -10, 2.8F, 10, 4);
        helmet.box(BRASS, -0.65F, -8, -11, 1.3F, 9, 2);
        helmet.box(GOLD, -0.8F, -16, -6, 1.6F, 8, 4);
        helmet.box(COBALT, -1.7F, -11, -11, 3.4F, 4, 2);
        helmet.box(ICE, -1, -10.5F, -11.5F, 2, 2.5F, 1);
        for (int index = -2; index <= 2; index = index + 1) {
            helmet.box(BRASS, index * 1.7F - 0.4F, -0.5F, -9.2F, 0.8F, 3.4F, 1.5F);
        }
        PartDefinition head = helmet.attach(root, "head", 0, -30, -4.7F);
        for (int side : new int[]{-1, 1}) {
            cheek(head, side);
            crest(head, side);
        }
    }

    /** 两片眉甲斜着向中心压低，额角的铜边比眼睛再向前探出三格模型像素 */
    private static void cheek(PartDefinition head, int side) {
        Blocks brow = Blocks.layered();
        brow.side(side, OXIDE, 0, -3.5F, -1.9F, 9, 3.7F, 7);
        brow.side(side, BRASS, 0, -0.5F, -2.5F, 9.2F, 1, 4);
        brow.side(side, BRONZE, 1, -2.7F, -2.2F, 7, 1.2F, 1);
        brow.side(side, AMBER, 0.4F, 0.6F, -0.1F, 5.6F, 1.85F, 1.2F);
        brow.side(side, LIGHT, 1, 0.8F, -0.35F, 3.9F, 1.15F, 1);
        brow.attach(head, "visor" + side, side * 1.1F, -4.4F, -9.5F, 0, -side * 0.19F, -side * 0.27F);
        Blocks cheek = Blocks.layered();
        cheek.side(side, TEAL, 0, -3, -2, 4, 8, 9);
        cheek.side(side, COPPER, 0, -1, -2.5F, 1.5F, 6.5F, 4);
        cheek.side(side, BRASS, 2, 0.6F, -2.25F, 1, 3.5F, 1);
        cheek.attach(head, "cheek" + side, side * 5, -1, -8, -0.13F, -side * 0.32F, side * 0.07F);
    }

    /** 冠角从耳轴向后上方伸展，外侧铜圈包住一颗蓝晶铆钉 */
    private static void crest(PartDefinition head, int side) {
        Blocks crown = Blocks.layered();
        crown.side(side, TEAL, 0, -4, -3, 4, 8, 7);
        crown.side(side, BRASS, 3, -3, -2.5F, 2, 6, 6);
        crown.side(side, INK, 4.7F, -2, -1.5F, 1, 4, 4);
        crown.side(side, ICE, 5.5F, -1, -0.5F, 1, 2, 2);
        crown.side(side, COPPER, 1, -11, -2, 4, 9, 4);
        crown.side(side, BRASS, 2, -15, -1.5F, 3, 5, 3);
        crown.side(side, GOLD, 3, -17.5F, -1, 2, 4, 2);
        crown.attach(head, "crown" + side, side * 7, -5, 0, -0.36F, 0, side * 0.37F);
    }
}
