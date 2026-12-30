package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 晶角鹿的体色、分叉晶角和对角步态 */
public final class HartModel extends EntityModel<Appearance> {
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart frontLeft;
    private final ModelPart frontRight;
    private final ModelPart backLeft;
    private final ModelPart backRight;

    /** 先烘焙静态几何体，再保留需要活动的关节 */
    public HartModel() {
        super(shape());
        head = root().getChild("head");
        tail = root().getChild("tail");
        frontLeft = root().getChild("front_left");
        frontRight = root().getChild("front_right");
        backLeft = root().getChild("back_left");
        backRight = root().getChild("back_right");
    }

    /** 躯干、颈部和腹部的白色毛边稍微错开，避免重叠闪烁 */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks body = new Blocks();
        body.box(CINNAMON, -4, 5, -8, 8, 8, 16);
        body.box(FAWN, -3.6F, 4.5F, -7, 7.2F, 1, 14);
        body.box(CREAM, -3.6F, 12.6F, -7, 7.2F, 1.1F, 14);
        body.box(CINNAMON, -3, 0, -9, 6, 9, 5);
        body.box(FAWN, -2.7F, -3, -10, 5.4F, 6, 5);
        body.box(IVORY, -2.1F, 1, -9.55F, 4.2F, 8, 1);
        body.box(CREAM, -1.6F, 8, -8.6F, 3.2F, 3, 1);
        for (int sign : new int[]{-1, 1}) {
            body.side(sign, CREAM, 3.97F, 7, -4, 0.12F, 1, 2);
            body.side(sign, IVORY, 3.97F, 6, 0, 0.12F, 1, 1);
            body.side(sign, MINT, 3.97F, 7, 3, 0.12F, 1.5F, 1.5F);
            body.side(sign, IVORY, 3.97F, 9, 1, 0.12F, 1, 1);
            body.side(sign, MINT, 3.97F, 6, 6, 0.12F, 1, 1);
            body.side(sign, CREAM, 3.97F, 9, 6, 0.12F, 1, 1);
        }
        body.attach(root, "body", 0, 0, 0);
        makeHead(root);
        makeLeg(root, "front_left", 2.7F, -5.7F, false);
        makeLeg(root, "front_right", -2.7F, -5.7F, false);
        makeLeg(root, "back_left", 2.7F, 5.5F, true);
        makeLeg(root, "back_right", -2.7F, 5.5F, true);
        Blocks tail = new Blocks();
        tail.box(IVORY, -1.45F, -3.6F, 0, 2.9F, 4.2F, 3);
        tail.box(FAWN, -1.55F, -1, -0.5F, 3.1F, 3, 3);
        tail.attach(root, "tail", 0, 6, 7);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 眼角的白点和宽耳朵在侧面也能看清 */
    private static void makeHead(PartDefinition root) {
        Blocks skull = new Blocks();
        skull.box(FAWN, -3.5F, -4, -5, 7, 6, 7);
        skull.box(IVORY, -2.8F, -1, -8, 5.6F, 3, 4);
        skull.box(HOOF, -2, -1.5F, -8.5F, 4, 1.8F, 1);
        skull.box(CREAM, -2.2F, 1.7F, -7.5F, 4.4F, 1, 5);
        for (int side : new int[]{-1, 1}) {
            skull.side(side, EYE, 2.15F, -2.6F, -5.16F, 1.45F, 1.85F, 1.5F);
            skull.side(side, IVORY, 2.2F, -2.55F, -5.25F, 0.62F, 0.68F, 0.25F);
            skull.side(side, CHESTNUT, 3, -6.5F, -1, 3, 4, 1.75F);
            skull.side(side, EAR, 3.5F, -5.9F, -1.12F, 2, 2.5F, 0.5F);
            skull.side(side, CHESTNUT, 5, -7.4F, -0.9F, 1.1F, 1.2F, 1.5F);
            antler(skull, side);
        }
        skull.attach(root, "head", 0, -1, -8);
    }

    /** 一根主角向外折两次，三根短叉由深蓝过渡到冰青色 */
    private static void antler(Blocks head, int sign) {
        head.side(sign, COBALT, 1.4F, -7, -2.8F, 1.6F, 3.5F, 1.6F);
        head.side(sign, BLUE, 1.45F, -8.35F, -2.75F, 5.3F, 1.5F, 1.5F);
        head.side(sign, SKY, 5.2F, -11.8F, -2.8F, 1.55F, 3.6F, 1.6F);
        head.side(sign, ICE, 5.2F, -13.1F, -2.8F, 1.55F, 1.3F, 1.6F);
        head.side(sign, BLUE, 6.7F, -10.2F, -2.7F, 3.1F, 1.35F, 1.4F);
        head.side(sign, ICE, 8.5F, -11.9F, -2.7F, 1.3F, 1.7F, 1.4F);
        head.side(sign, SKY, 2.8F, -10, -2.7F, 1.4F, 1.65F, 1.4F);
        head.side(sign, ICE, 2.8F, -11, -2.7F, 1.4F, 1, 1.4F);
    }

    /** 四肢在肩胛和髋部摆动，后腿多一段向后弯的跗关节 */
    private static void makeLeg(PartDefinition root, String name, float x, float z, boolean hind) {
        Blocks leg = new Blocks();
        float ankle = 0;
        if (hind) {
            ankle = 1.0F;
        }
        leg.box(CINNAMON, -1.5F, -2, -1.6F, 3, 6, 3.2F);
        leg.box(FAWN, -1.25F, 3.8F, -1.25F + ankle, 2.5F, 3.3F, 2.5F);
        leg.box(CREAM, -1.1F, 7, -1.1F + ankle, 2.2F, 2, 2.2F);
        leg.box(NAVY, -1, 9, -1 + ankle, 2, 2.3F, 2);
        leg.box(HOOF, -1.15F, 11.25F, -1.65F + ankle, 2.3F, 1.75F, 2.8F);
        leg.attach(root, name, x, 11, z);
    }

    /** 客户端入口按注册名关联模型 */
    public static void register() {
        AnimalView.register("glimmer_hart", HartModel::new, 0.53F, 5);
    }

    /** 头随目光轻转，行走时对角腿同向运动 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        head.xRot = (float) Math.toRadians(state.xRot * 0.65);
        head.yRot = (float) Math.toRadians(state.yRot * 0.72);
        tail.yRot = (float) Math.sin(state.ageInTicks * 0.14) * 0.19F;
        float swing = (float) Math.cos(state.walkAnimationPos * 0.68) * state.walkAnimationSpeed;
        frontLeft.xRot = swing;
        backRight.xRot = swing;
        frontRight.xRot = -swing;
        backLeft.xRot = -swing;
    }
}
