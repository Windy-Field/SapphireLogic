package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 零号救援机的承重梁、肩甲、卷扬机和分体胸甲，正前方是负 Z，脚底高度是 24 */
final class ListenerFrame {
    static final int[] SIDES = {-1, 1};
    static final float BODY_HEIGHT = 10;

    /** 各个总成使用独立关节，铜甲和蓝晶共用同一套模型坐标 */
    static ModelPart build() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = chassis(root);
        gearbox(body);
        projector(body);
        ListenerAerial.mount(body);
        for (int side : SIDES) {
            shoulder(body, side);
            shutter(body, side);
            ListenerGrapnel.mount(body, side);
            for (int index = 0; index < 3; index = index + 1) {
                ListenerLeg.mount(root, side, index);
            }
        }
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 下方留下能看穿的双纵梁，机腹通过三根横轴把重量分给六条腿 */
    private static PartDefinition chassis(PartDefinition root) {
        Blocks frame = Blocks.layered();
        frame.box(INK, -6, -3, -5.5F, 12, 7, 12);
        frame.box(TEAL, -4.84F, -4.5F, -4, 9.68F, 3, 10);
        frame.box(NAVY, -4.5F, 4, -5, 9, 2, 11);
        frame.box(COPPER, -3, 5.8F, -3, 6, 1, 6);
        for (int side : SIDES) {
            frame.side(side, BRONZE, 4.6F, 2.5F, -6.6F, 2.3F, 2.3F, 14);
            frame.side(side, BRASS, 5.7F, 3.8F, -6, 1.5F, 0.85F, 12);
            frame.side(side, INDIGO, 2.5F, 5.6F, -5, 1.4F, 1.75F, 11);
            frame.side(side, COPPER, 4.8F, -1.8F, -5.2F, 1.6F, 2, 11);
            frame.side(side, BRASS, 4.9F, -2.6F, -4.6F, 1.2F, 0.9F, 9.8F);
        }
        for (int axle = -4; axle <= 4; axle = axle + 4) {
            frame.box(INDIGO, -7.4F, 2.3F, axle - 1.15F, 14.8F, 2.4F, 2.3F);
        }
        return frame.attach(root, "body", 0, BODY_HEIGHT, 0);
    }

    /** 机背下部是带防护栅的散热器，上部的破拆弹匣向后错开，侧面能看到两组输送管 */
    private static void gearbox(PartDefinition body) {
        Blocks back = Blocks.layered();
        // 背箱嵌在主梁里，侧边和底面都让出一条接缝
        back.box(BRONZE, -5.85F, -4, 4, 11.7F, 7.86F, 4);
        back.box(TEAL, -6.5F, -3, 7, 13, 6, 1.7F);
        back.box(EYE, -5.5F, -2.2F, 8.5F, 11, 4.8F, 0.7F);
        for (int side : SIDES) {
            back.side(side, COPPER, 5.4F, -4.5F, 5.2F, 1.6F, 8, 3);
            back.side(side, BRASS, 5.52F, -3.35F, 8, 0.84F, 6.35F, 1.18F);
            back.side(side, TEAL, 2, -6, 4, 3, 3, 3);
            back.side(side, COPPER, 2.25F, -6.7F, 4, 2.5F, 2, 3.35F);
            for (int offset = 0; offset < 3; offset = offset + 1) {
                back.side(side, INK, 2.6F, -7.05F, 4.2F + offset, 1.8F, 0.7F, 0.55F);
            }
            back.side(side, GOLD, 4, 3.1F, 6, 1.6F, 1.5F, 2.6F);
            back.side(side, AMBER, 4.2F, 3.4F, 8.65F, 1.2F, 0.75F, 0.5F);
        }
        back.attach(body, "back", 0, 0, 0);
        for (int row = 0; row < 4; row = row + 1) {
            Blocks slat = new Blocks();
            slat.box(OXIDE, -5.25F, -0.3F, 0, 10.5F, 0.65F, 1.5F);
            slat.attach(body, "grille" + row, 0, -1.7F + 1.15F * row, 9, -0.38F, 0, 0);
        }
        Blocks breech = Blocks.layered();
        breech.box(INK, -2.5F, -2.2F, -2, 5, 4, 4);
        breech.box(COPPER, -2.8F, -3.4F, -2.4F, 5.6F, 1.4F, 4.8F);
        breech.box(EYE, -2.2F, -3.6F, -1.75F, 4.4F, 0.4F, 3.5F);
        breech.box(SKY, -1.5F, -3.68F, -1.2F, 3, 0.28F, 2.4F);
        breech.attach(body, "breech", 0, -4.35F, 1.5F);
    }

    /** 旋转四十五度的切面晶柱插在绝缘槽里，三组导轨把它推到打开的甲片前 */
    private static void projector(PartDefinition body) {
        Blocks seat = Blocks.layered();
        seat.box(INK, -5.15F, -4, -0.5F, 10.3F, 7.8F, 2.8F);
        for (int row = -2; row <= 2; row = row + 2) {
            seat.box(INDIGO, -6.4F, row - 0.5F, -1, 12.8F, 0.85F, 1.5F);
            seat.box(BRASS, -4.6F, row - 0.24F, -1.25F, 9.2F, 0.45F, 1);
        }
        // 导轨向上略倾，晶核前送时不会与导轨的宽面平行重叠
        seat.attach(body, "rails", 0, 1.2F, -6.4F, 0.04F, 0, 0);
        Blocks core = Blocks.layered();
        core.box(BRONZE, -3.35F, -3.35F, -0.5F, 6.7F, 6.7F, 3.4F);
        core.box(BRASS, -3.1F, -3.1F, -1, 6.2F, 6.2F, 1);
        core.box(EYE, -2.75F, -2.75F, -1.4F, 5.5F, 5.5F, 1.1F);
        core.box(COBALT, -2.38F, -2.38F, -1.85F, 4.76F, 4.76F, 1);
        core.box(BLUE, -1.9F, -1.9F, -2.4F, 3.8F, 3.8F, 1);
        core.box(SKY, -1.38F, -1.38F, -2.9F, 2.76F, 2.76F, 1);
        core.box(ICE, -0.85F, -0.85F, -3.35F, 1.7F, 1.7F, 1);
        core.box(LIGHT, -0.42F, -0.42F, -3.64F, 0.84F, 0.84F, 0.5F);
        for (int edge : SIDES) {
            for (int tip : SIDES) {
                core.box(BRASS, edge * 2.35F - 0.32F, tip * 2.35F - 0.32F, -1.8F, 0.64F, 0.64F, 0.71F);
                core.box(INK, edge * 2.35F - 0.16F, tip * 2.35F - 0.16F, -1.95F, 0.32F, 0.32F, 0.35F);
            }
        }
        for (int side : SIDES) {
            core.side(side, MINT, 2.4F, -1, -1.8F, 0.52F, 2, 0.55F);
            core.box(COPPER, -1, side * 2.9F - 0.4F, -1.45F, 2, 0.8F, 1);
        }
        core.attach(body, "core", 0, 1.2F, -5.8F, 0.7854F);
        Blocks key = Blocks.layered();
        key.box(INK, -0.45F, -4, -0.45F, 0.9F, 4, 0.9F);
        key.box(BRASS, -1.15F, -4.5F, -0.75F, 2.3F, 1.75F, 1.5F);
        key.box(LIGHTNING, -0.8F, -4.25F, -1, 1.6F, 1, 0.5F);
        key.box(RUST, -1.25F, -0.8F, -0.75F, 2.5F, 1.6F, 2.4F);
        key.attach(body, "hammer", 0, 5.4F, -12.15F);
    }

    /** 侧面护肩沿斜撑外翻，下面露出分开的液压管、绞盘和轴帽 */
    private static void shoulder(PartDefinition body, int side) {
        Blocks shell = Blocks.layered();
        shell.side(side, INK, 0, -1.2F, -4.8F, 4.5F, 5.4F, 10);
        shell.side(side, BRONZE, 0, -2, -5.3F, 4.7F, 2.2F, 11);
        shell.side(side, OXIDE, 0.25F, -2.8F, -5, 4.8F, 2.3F, 10.5F);
        shell.side(side, TEAL, 3.9F, -1.9F, -4, 1.8F, 4.8F, 8.6F);
        shell.side(side, GOLD, 4.9F, -2.1F, -3.5F, 0.8F, 0.8F, 7.6F);
        shell.side(side, COPPER, 0.4F, -2.35F, -5.7F, 4.7F, 3.4F, 1.6F);
        shell.side(side, TEAL, 0.7F, -2.55F, -5.95F, 4.1F, 2.8F, 0.8F);
        shell.side(side, LIGHTNING, 1.1F, -1.55F, -6.35F, 3.1F, 0.75F, 0.6F);
        for (int ridge = 0; ridge < 4; ridge = ridge + 1) {
            shell.side(side, COPPER, 0.35F, -3.18F, -3.1F + ridge * 2, 4.4F, 0.8F, 0.7F);
        }
        shell.side(side, RUST, 5, -1, -2, 1.2F, 4.4F, 4.4F);
        shell.side(side, BRASS, 5.7F, -0.45F, -1.45F, 1, 3.3F, 3.3F);
        shell.side(side, INK, 6.6F, 0.2F, -0.8F, 0.7F, 2, 2);
        shell.side(side, GOLD, 7.1F, 0.7F, -0.3F, 0.5F, 1, 1);
        Blocks split = Blocks.layered();
        split.side(side, ListenerAerial.CRIMSON, 4.5F, -3.6F, -4.3F, 3, 2.35F, 7.6F);
        for (int slit = 0; slit < 3; slit = slit + 1) {
            split.side(side, ListenerAerial.SIGNAL_RED, 5, -3.82F, -4 + slit * 2, 2.25F, 0.55F, 0.9F);
            split.side(side, ListenerAerial.SIGNAL_RED, 7.4F, -3.35F, -4 + slit * 2, 0.44F, 1.45F, 0.9F);
        }
        split.attach(body, "wound" + side, 0, 0, 0);
        shell.attach(body, "shoulder" + side, side * 5.2F, -1.6F, 0, -0.1F, -0.12F * side, 0.34F * side);
        for (int hose = 0; hose < 2; hose = hose + 1) {
            Blocks pipe = Blocks.layered();
            pipe.side(side, RUST, 0, 0, -1, 0.9F, 1.1F, 8.8F);
            pipe.side(side, BRASS, -0.14F, -0.12F, -1.5F, 1.18F, 1.34F, 1.1F);
            pipe.side(side, COPPER, -0.14F, -0.12F, 6.4F, 1.18F, 1.34F, 1.6F);
            pipe.attach(body, "pipe" + side + "_" + hose, side * 9.1F, hose * 1.36F, 0.6F,
                    0.05F, -0.44F * side, 0);
        }
    }

    /** 胸甲两侧都有独立滑轨，深钢底上的琥珀橙警戒条跟随整块护甲移动 */
    private static void shutter(PartDefinition body, int side) {
        Blocks shell = Blocks.layered();
        // 两片胸甲向内倾斜，背衬的内侧要短于正面，合上时才不会相互穿过
        shell.side(side, BRONZE, 0.65F, -3.9F, -0.6F, 6.3F, 7.9F, 2.5F);
        shell.side(side, COPPER, 0.17F, -3.35F, -1.15F, 6.9F, 6.9F, 1.3F);
        shell.side(side, TEAL, 0.55F, -3, -1.5F, 5.8F, 6, 1);
        shell.side(side, OXIDE, 1.15F, -2.7F, -1.85F, 4.65F, 5.1F, 0.9F);
        shell.side(side, BRASS, 0.07F, -3.5F, -1.75F, 0.62F, 6.2F, 0.8F);
        shell.side(side, GOLD, 1.4F, 3.35F, -1.4F, 3.95F, 0.9F, 1.5F);
        for (int row : SIDES) {
            shell.side(side, INK, 5.15F, row * 2.3F - 0.6F, -2, 1.3F, 1.3F, 0.65F);
            shell.side(side, BRASS, 5.45F, row * 2.3F - 0.3F, -2.18F, 0.7F, 0.7F, 0.5F);
        }
        PartDefinition plate = shell.attach(body, "plate" + side, 0, 1.2F, -9.25F, 0, -side * 0.29F, 0);
        for (int row : SIDES) {
            Blocks stripe = Blocks.layered();
            stripe.side(side, INK, 0.08F, -0.44F, -0.38F, 4.02F, 0.88F, 0.65F);
            stripe.side(side, AMBER, 0.12F, -0.39F, -0.53F, 3.81F, 0.78F, 0.35F);
            stripe.side(side, GOLD, 0.2F, -0.32F, -0.61F, 3.6F, 0.2F, 0.12F);
            stripe.attach(plate, "stripe" + row, side * 1.28F, row * 0.38F, -1.99F, side * row * 0.46F);
        }
    }
}
