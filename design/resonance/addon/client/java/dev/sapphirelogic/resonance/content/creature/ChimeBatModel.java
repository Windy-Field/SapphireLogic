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

/** 鸣晶蝠有两层折翼和紫晶耳尖，蓄力时张翼并点亮喉部的共鸣囊 */
public final class ChimeBatModel extends EntityModel<Appearance> {
    private final ModelPart head;
    private final ModelPart left;
    private final ModelPart right;
    private final ModelPart leftTip;
    private final ModelPart rightTip;

    /** 外翼从腕部折叠，头部和两片耳朵一同转动 */
    public ChimeBatModel() {
        super(shape());
        head = root().getChild("head");
        left = root().getChild("left");
        right = root().getChild("right");
        leftTip = left.getChild("tip");
        rightTip = right.getChild("tip");
    }

    /** 身体短而圆，下方露出两只小爪 */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks body = new Blocks();
        body.box(INK, -3.5F, 15.8F, -2.5F, 7, 6.8F, 6);
        body.box(NAVY, -2.6F, 17, -2.7F, 5.2F, 5, 1.3F);
        body.box(SEAM, -1.5F, 18.8F, -2.9F, 3, 2, 0.65F);
        body.box(BLUE, -0.55F, 20.8F, -2.8F, 1.1F, 0.96F, 0.52F);
        for (int side : new int[]{-1, 1}) {
            body.side(side, VIOLET, 1.3F, 22.3F, 0.2F, 1, 1.7F, 1.4F);
        }
        body.attach(root, "body", 0, 0, 0);
        face(root);
        wing(root, "left", 1);
        wing(root, "right", -1);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 两只耳朵分三层收尖，口鼻贴脸，避免犬类的长吻轮廓 */
    private static void face(PartDefinition root) {
        Blocks mask = new Blocks();
        mask.box(INDIGO, -4, -3, -3.5F, 8, 6.5F, 6);
        mask.box(INK, -3.85F, -1.5F, -3.65F, 7.7F, 3.1F, 0.3F);
        mask.box(LILAC, -0.9F, 0.45F, -4.32F, 1.8F, 1.1F, 0.98F);
        for (int side : new int[]{-1, 1}) {
            mask.side(side, ICE, 1.5F, -1.1F, -3.85F, 1.3F, 1.55F, 0.34F);
            mask.side(side, SEAM, 1.85F, -0.95F, -4.05F, 0.7F, 1.1F, 0.26F);
            mask.side(side, IVORY, 0.88F, 1.56F, -3.61F, 0.75F, 1.22F, 0.64F);
            mask.side(side, INDIGO, 2, -6.7F, -1, 3.7F, 4.6F, 1.9F);
            mask.side(side, VIOLET, 2.6F, -6.1F, -1.2F, 2.5F, 3.4F, 0.5F);
            mask.side(side, LILAC, 3.4F, -7.9F, -0.95F, 1.8F, 2.15F, 1.3F);
            mask.side(side, ICE, 4.2F, -8.65F, -0.95F, 1, 0.95F, 1.2F);
        }
        mask.attach(root, "head", 0, 15.8F, -2.5F);
    }

    /** 肩部和腕部各有一片扇形翼膜，后缘用递减的方块切出窄齿 */
    private static void wing(PartDefinition root, String name, int side) {
        Blocks inner = new Blocks();
        inner.side(side, INK, 0, -1.3F, -1.1F, 6.7F, 1.6F, 1.8F);
        inner.side(side, INDIGO, 0, -0.3F, -0.4F, 6.6F, 6.6F, 0.9F);
        inner.side(side, VIOLET, 0.8F, 0.2F, -0.52F, 5.2F, 4, 0.3F);
        inner.side(side, LILAC, 1, 0.25F, -0.68F, 3.8F, 0.78F, 0.23F);
        inner.side(side, INK, 5.65F, 0, -0.65F, 1, 7.5F, 1.45F);
        PartDefinition elbow = inner.attach(root, name, 3 * side, 16.4F, 0.4F);
        Blocks outer = new Blocks();
        for (int panel = 0; panel < 4; panel = panel + 1) {
            float x = panel * 2;
            float height = 6.6F - panel * 1.35F;
            outer.side(side, INDIGO, x, 0, -0.45F, 2, height, 0.94F);
            outer.side(side, VIOLET, x, 0.2F, -0.62F, 2, height * 0.55F, 0.2F);
        }
        outer.side(side, INK, 0, -1.1F, -0.85F, 8, 1.45F, 1.5F);
        outer.side(side, LILAC, 0.2F, -1.8F, -0.65F, 1.2F, 1, 1.2F);
        outer.attach(elbow, "tip", 6.5F * side, -0.2F, 0);
    }

    /** 旧世界仍可按同一个实体 ID 载入新外观 */
    public static void register() {
        AnimalView.register("echo_prowler", ChimeBatModel::new, 0.29F, 6);
    }

    /** 两组关节错开半拍，蓄力时收小拍翼幅度 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float phase = state.ageInTicks * 0.63F;
        float swing = 0.63F;
        if (state.bright) {
            swing = 0.22F;
        }
        left.zRot = (float) Math.sin(phase) * swing - 0.2F;
        right.zRot = -left.zRot;
        leftTip.zRot = (float) Math.sin(phase - 0.8F) * swing * 0.88F + 0.22F;
        rightTip.zRot = -leftTip.zRot;
        head.xRot = (float) Math.toRadians(state.xRot * 0.6);
        head.yRot = (float) Math.toRadians(state.yRot * 0.5);
    }
}
