package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Blocks;
import dev.sapphirelogic.resonance.tools.model.StrideModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 芦背龟的背甲由一圈琥珀边缘、六枚甲片和两撮水草组成 */
public final class ReedbackModel extends StrideModel {
    private final ModelPart reeds;

    /** 使用四脚慢行的基础步态 */
    public ReedbackModel() {
        super(shape());
        reeds = root().getChild("reeds");
    }

    /** 甲片压住深绿色底壳，脚和头各有独立的收缩关节 */
    private static MeshDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks shell = new Blocks();
        Blocks tufts = new Blocks();
        shell.box(SAND, -5.85F, 20, -6.5F, 11.7F, 2.6F, 13);
        shell.box(BRONZE, -7.1F, 18, -7.65F, 14.2F, 2.8F, 15.3F);
        shell.box(HONEY, -7.3F, 18.35F, -7.8F, 14.6F, 1.05F, 15.6F);
        shell.box(TEAL, -6.55F, 15.8F, -6.95F, 13.1F, 2.2F, 13.9F);
        for (int side : new int[]{-1, 1}) {
            for (int section = -1; section <= 1; section = section + 1) {
                shell.side(side, OXIDE, 0.3F, 14.6F, 4.4F * section - 2, 5.6F, 1.2F, 4);
                shell.side(side, MINT, 4.3F, 14.5F, 4.4F * section - 1.2F, 1.35F, 0.14F, 2.18F);
            }
            tufts.side(side, BRONZE, 1.12F, 12.7F, 1, 0.6F, 2, 0.6F);
            tufts.side(side, AMBER, 0.87F, 11, 0.8F, 1.1F, 1.8F, 1.03F);
            tufts.side(side, GOLD, 1, 10.8F, 0.9F, 0.8F, 0.4F, 0.8F);
        }
        shell.attach(root, "body", 0, 0, 0);
        tufts.attach(root, "reeds", 0, 0, 0);
        Blocks face = new Blocks();
        face.box(OXIDE, -2.86F, -2, -4.5F, 5.72F, 4, 5.4F);
        face.box(SAND, -2.68F, 0.88F, -4.6F, 5.36F, 1.24F, 4.3F);
        for (int side : new int[]{-1, 1}) {
            face.side(side, EYE, 1.65F, -1.23F, -4.65F, 1, 1.47F, 1.2F);
            face.side(side, IVORY, 1.78F, -1.28F, -4.7F, 0.42F, 0.44F, 0.4F);
            face.side(side, GOLD, 2.82F, 0.1F, -3, 0.22F, 0.73F, 2.4F);
        }
        face.attach(root, "head", 0, 20.5F, -6.4F);
        Blocks tail = new Blocks();
        tail.box(TEAL, -1, 0, 0, 2, 1.44F, 2.8F);
        tail.attach(root, "tail", 0, 20.4F, 6.9F);
        Blocks foot = new Blocks();
        foot.box(TEAL, -1.7F, 0, -1.9F, 3.4F, 2.75F, 3.8F);
        foot.box(OXIDE, -1.9F, 2.51F, -2.3F, 3.8F, 0.99F, 4);
        legs(root, foot, 5.4F, 3.5F, 4.65F);
        return mesh;
    }

    /** 注册芦背龟的专用背甲轮廓 */
    public static void register() {
        AnimalView.register("reedback", ReedbackModel::new, 0.48F, 1);
    }

    /** 缩壳时四肢和头都退到甲壳边缘内侧 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        reeds.visible = state.harvest;
        if (state.bright) {
            head.z = -2.7F;
            head.y = 19.5F;
            head.xRot = 0;
            head.yRot = 0;
            tail.z = 3;
            for (ModelPart leg : legs) {
                leg.y = 18.8F;
                leg.x = leg.x * 0.65F;
                leg.xRot = 0;
            }
        }
    }
}
