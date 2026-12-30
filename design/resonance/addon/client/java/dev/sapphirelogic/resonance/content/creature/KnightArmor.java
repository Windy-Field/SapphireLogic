package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 铜甲骑士的盔面、弧形胸甲、线圈背架和腿甲。上身绕腰甲前倾，双脚单独迈步 */
final class KnightArmor {
    private static final int HIP = 5;

    /** 双臂、盾牌和长枪以肩轴为基准安装，胸甲俯冲时武器也会跟着移动 */
    static ModelPart build() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition torso = body(root);
        PartDefinition helm = helmet(torso);
        plume(helm);
        pack(torso);
        for (int side : new int[]{-1, 1}) {
            breastplate(torso, side);
            visor(helm, side);
            leg(root, side);
            KnightWeapons.arm(torso, side);
        }
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 盔甲包住一层深蓝内衬，中央的菱形蓝晶和腰带扣互相呼应 */
    private static PartDefinition body(PartDefinition root) {
        Blocks torso = Blocks.layered();
        torso.box(INK, -8, -19, -5, 16, 19, 11);
        torso.box(BRONZE, -9, -16, -6, 18, 9, 13);
        torso.box(RUST, -9, -5, -5.8F, 18, 6, 11.6F);
        torso.box(TEAL, -9.5F, -3, -6.1F, 19, 3.2F, 12.2F);
        torso.box(BRASS, -3, -3.5F, -7, 6, 4, 2);
        torso.box(BRONZE, -2, -2.8F, -7.5F, 4, 2.6F, 1);
        torso.box(GOLD, -1, -2.3F, -8, 2, 1.6F, 1);
        torso.box(BRONZE, -2.5F, -17, -9, 5, 12, 4);
        torso.box(SEAM, -0.85F, -15, -9.5F, 1.7F, 10, 1);
        for (int side : new int[]{-1, 1}) {
            torso.side(side, OXIDE, 8, -10, -3.6F, 2, 7, 9);
            torso.side(side, BRONZE, 9, -16.5F, -2.8F, 6, 4.5F, 6);
        }
        PartDefinition joint = torso.attach(root, "torso", 0, HIP, 0);
        Blocks jewel = Blocks.layered();
        jewel.box(BRASS, -2.8F, -2.8F, -1, 5.6F, 5.6F, 2);
        jewel.box(INK, -2.1F, -2.1F, -1.3F, 4.2F, 4.2F, 1);
        jewel.box(SKY, -1.5F, -1.5F, -1.8F, 3, 3, 1);
        jewel.box(ICE, -1, -1, -2, 1.6F, 1.6F, 0.6F);
        jewel.attach(joint, "gem", 0, -12, -9.6F, (float) (Math.PI / 4));
        return joint;
    }

    /** 左右甲片顺着肋骨后掠，腰侧的三层铜叶不遮住活动的膝关节 */
    private static void breastplate(PartDefinition torso, int side) {
        Blocks shell = Blocks.layered();
        shell.side(side, COPPER, 0, -5, -1, 9, 8, 6);
        shell.side(side, RUST, 0.5F, -3.5F, -1.4F, 7.8F, 5.5F, 2);
        shell.side(side, BRASS, 0, -5.7F, -1.6F, 9.6F, 1.5F, 3);
        shell.side(side, INK, 2.5F, -2.7F, -1.8F, 5.5F, 1.4F, 1);
        shell.side(side, SEAM, 3, -2.4F, -2.1F, 4.3F, 0.8F, 0.8F);
        for (int index = 0; index < 3; index = index + 1) {
            float top = 1 + index * 2.1F;
            shell.side(side, BRONZE, 0.3F, top, -0.5F, 8, 2.4F, 4);
            shell.side(side, COPPER, 0.6F, top, -0.9F, 8, 1.8F, 1);
            shell.side(side, GOLD, 7, top + 0.35F, -1.2F, 1, 0.9F, 1);
        }
        shell.attach(torso, "chest" + side, side * 1.4F, -12, -8, -0.08F, -side * 0.49F, -side * 0.12F);
        Blocks skirt = Blocks.layered();
        skirt.side(side, RUST, 0, 0, -0.5F, 8.7F, 5.9F, 2);
        skirt.side(side, BRASS, 0.3F, 4.8F, -0.8F, 8.3F, 1, 1);
        for (int edge = 0; edge < 3; edge = edge + 1) {
            skirt.side(side, COPPER, 0.5F + edge * 2.7F, 0.2F, -1, 2.1F, 4.4F, 1);
        }
        skirt.attach(torso, "skirt" + side, side, 0, -6.6F, -0.35F, -side * 0.29F, -side * 0.08F);
    }

    /** 头盔前方留出狭长的眼孔，头顶的铜槽用来固定向后拖曳的盔缨 */
    private static PartDefinition helmet(PartDefinition torso) {
        Blocks mask = Blocks.layered();
        mask.box(INK, -5.5F, -9, -6, 11, 11, 12);
        mask.box(RUST, -6.5F, -10, -5.5F, 13, 6, 12);
        mask.box(COPPER, -5, -12, -4.5F, 10, 4, 10);
        mask.box(BRASS, -1.7F, -13, -5, 3.4F, 3, 11);
        mask.box(EYE, -5.6F, -6, -7, 11.2F, 4, 2);
        mask.box(BRONZE, -4, -3, -7.5F, 8, 5, 4);
        mask.box(BRASS, -0.9F, -8.4F, -9.1F, 1.8F, 10, 3);
        mask.box(TEAL, -2.3F, -10.5F, -8, 4.6F, 4, 2);
        mask.box(SEAM, -1.15F, -9.8F, -8.5F, 2.3F, 2.3F, 1);
        return mask.attach(torso, "helm", 0, -19, -1.6F);
    }

    /** 把眉甲和护颊分别绕到头盔侧面，正面能从铜缝中看见蓝光 */
    private static void visor(PartDefinition helm, int side) {
        Blocks sidePlate = Blocks.layered();
        sidePlate.side(side, COPPER, 0, -4, -1, 6.8F, 4.2F, 4.5F);
        sidePlate.side(side, BRASS, 0, -0.9F, -1.4F, 7.3F, 1.3F, 3.4F);
        sidePlate.side(side, SKY, 0.2F, 0.55F, 0, 4.7F, 1.6F, 2);
        sidePlate.side(side, ICE, 0.6F, 0.75F, -0.3F, 3.9F, 1.1F, 0.7F);
        sidePlate.side(side, RUST, 0, 2.3F, -1, 5.8F, 4.2F, 4);
        sidePlate.side(side, GOLD, 5.3F, 1.5F, -0.8F, 1, 5, 1.8F);
        for (int slot = 0; slot < 3; slot = slot + 1) {
            sidePlate.side(side, INK, 0.7F + slot * 1.45F, 3, -1.3F, 0.8F, 2.7F, 0.6F);
        }
        sidePlate.attach(helm, "visor" + side, side, -5.4F, -8.5F, 0, -side * 0.41F, -side * 0.16F);
        Blocks hinge = Blocks.layered();
        hinge.side(side, OXIDE, 5.5F, -7, -3.5F, 2.6F, 8, 8);
        hinge.side(side, GOLD, 7.8F, -6, -2.5F, 1.1F, 4, 4);
        hinge.side(side, TEAL, 8.5F, -5.2F, -1.8F, 1, 2.4F, 2.4F);
        hinge.side(side, COPPER, 6, -9, 0, 1.5F, 3, 8);
        hinge.attach(helm, "hinge" + side, 0, 0, 0);
    }

    /** 分三束的蓝绿盔缨从头顶向背后弯，骑士急停时末端还会继续摆动 */
    private static void plume(PartDefinition helm) {
        Blocks feathers = Blocks.layered();
        feathers.box(TEAL, -1.6F, -3, -3.5F, 3.2F, 4.2F, 10);
        feathers.box(OXIDE, -1.35F, -5.3F, -1, 2.7F, 3.5F, 12);
        feathers.box(MINT, -0.77F, -6, 1, 1.54F, 1.5F, 7);
        feathers.box(TEAL, -1.5F, -4.6F, 7, 3, 5, 7);
        feathers.box(OXIDE, -1.25F, -2, 11, 2.5F, 6, 5);
        feathers.box(MINT, -0.75F, 2, 14, 1.5F, 4, 3);
        feathers.attach(helm, "plume", 0, -12.5F, 0, -0.08F, 0, 0);
    }

    /** 两排线圈把背甲撑离身体，背心的蓝晶导槽通向肩甲 */
    private static void pack(PartDefinition torso) {
        Blocks frame = Blocks.layered();
        frame.box(TEAL, -7.85F, -17, 4, 15.7F, 12, 6);
        frame.box(INK, -2, -16, 9.5F, 4, 10, 1);
        frame.box(SEAM, -1, -15, 10, 2, 8, 1);
        for (int side : new int[]{-1, 1}) {
            frame.side(side, BRONZE, 3, -18, 7, 4.8F, 15, 5);
            frame.side(side, SKY, 4, -20, 8, 3, 17, 4.6F);
            for (int y = -18; y <= -5; y = y + 3) {
                frame.side(side, COPPER, 2.7F, y, 7, 5.5F, 1.7F, 6.3F);
                frame.side(side, BRASS, 3.1F, y, 12.8F, 4.7F, 0.62F, 1);
            }
            frame.side(side, RUST, 1.1F, -4.82F, 5, 7.7F, 3.85F, 3);
        }
        frame.attach(torso, "coils", 0, 0, 0);
        Blocks cape = Blocks.layered();
        cape.box(NAVY, -7, 0, 0, 14, 11, 1.7F);
        cape.box(TEAL, -6, 1, 1, 12, 10, 1);
        cape.box(GOLD, -6.5F, 8, 1.8F, 13, 0.85F, 0.6F);
        for (int side : new int[]{-1, 1}) {
            cape.side(side, TEAL, 1, 10, 0, 5, 4, 2);
            cape.side(side, BRASS, 4.6F, 9, 1.8F, 0.75F, 4, 0.6F);
        }
        cape.attach(torso, "cape", 0, -4, 7.7F);
    }

    /** 胯部和膝盖分别转动，前脚负责压住枪尖，后脚负责蹬地 */
    private static void leg(PartDefinition root, int side) {
        Blocks thigh = Blocks.layered();
        thigh.box(INK, -3, 0, -3.5F, 6, 10, 7);
        thigh.box(RUST, -3.5F, 3, -4, 7, 4, 8);
        thigh.side(side, BRASS, 3, 5.5F, -2, 1.7F, 4, 4);
        PartDefinition hip = thigh.attach(root, "leg" + side, 5.2F * side, HIP, -side * 1.6F);
        Blocks boot = Blocks.layered();
        boot.box(COPPER, -3.8F, -1, -4, 7.6F, 8, 8);
        boot.box(OXIDE, -4, -2, -5, 8, 4, 9);
        boot.box(BRASS, -2.5F, -1.2F, -5.6F, 5, 2.2F, 1.2F);
        boot.box(TEAL, -1.5F, -0.75F, -6, 3, 1.4F, 1);
        boot.box(BRONZE, -4, 6, -4, 8, 5, 9);
        boot.box(INK, -4.4F, 8.2F, -7, 8.8F, 2.8F, 11);
        boot.box(RUST, -4.4F, 7.5F, -7.2F, 8.8F, 1.7F, 11.2F);
        boot.box(BRASS, -0.7F, 2, -4.7F, 1.4F, 5.5F, 1);
        for (int toe = -1; toe <= 1; toe = toe + 1) {
            boot.box(COPPER, toe * 2.6F - 1.1F, 7, -7.8F, 2.2F, 2.4F, 2.6F);
        }
        boot.attach(hip, "knee", 0, 8, 0);
    }
}
