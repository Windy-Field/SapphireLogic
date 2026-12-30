package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Blocks;
import dev.sapphirelogic.resonance.tools.model.StrideModel;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 铃角羊的卷角环抱耳朵，厚毛下露出一枚蓝芯铜铃 */
public final class ChimeRamModel extends StrideModel {
    /** 按羊的体形装配头、尾与四蹄 */
    public ChimeRamModel() {
        super(shape());
    }

    /** 毛色从乳白背脊过渡到沙色腿根 */
    private static MeshDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks fleece = new Blocks();
        fleece.box(CREAM, -6, 6, -8, 12, 10, 16);
        fleece.box(IVORY, -5.4F, 5, -7.3F, 10.8F, 2, 14.6F);
        fleece.box(SAND, -5.5F, 15, -7.5F, 11, 2, 15);
        fleece.box(OXIDE, -5.2F, 7, -9.3F, 10.4F, 6, 2);
        fleece.box(BRASS, -2.4F, 12, -10, 4.8F, 3.8F, 2.5F);
        fleece.box(SEAM, -1.5F, 12.6F, -10.1F, 3, 2.2F, 0.5F);
        fleece.box(GOLD, -0.9F, 15.8F, -9.8F, 1.8F, 1.4F, 1.8F);
        fleece.attach(root, "body", 0, 0, 0);
        Blocks tail = new Blocks();
        tail.box(IVORY, -1.85F, 0, 0, 3.7F, 5, 2.8F);
        tail.attach(root, "tail", 0, 7, 7.5F);
        Blocks leg = new Blocks();
        leg.box(SAND, -1.55F, 0, -1.55F, 3.1F, 8, 3.1F);
        leg.box(HOOF, -1.7F, 8, -1.9F, 3.4F, 2, 3.6F);
        legs(root, leg, 3.8F, 10, 5);
        face(root);
        return mesh;
    }

    /** 用四段颜色不同的角节围出空心的回卷 */
    private static void face(PartDefinition root) {
        Blocks head = new Blocks();
        head.box(FAWN, -4, -4, -6.5F, 8, 8.5F, 7);
        head.box(IVORY, -4.3F, -4.8F, -6.7F, 8.6F, 2.9F, 7.4F);
        head.box(CREAM, -3, 0.5F, -8.4F, 6, 4, 3);
        head.box(HOOF, -1.3F, 1, -8.7F, 2.6F, 1.3F, 0.6F);
        for (int side : new int[]{-1, 1}) {
            head.side(side, EYE, 2, -1.3F, -6.68F, 1.3F, 1.8F, 0.4F);
            head.side(side, EAR, 3.6F, -1, -3.8F, 3.2F, 2, 2);
            head.side(side, BRONZE, 3.8F, -5.1F, -4.2F, 3.1F, 2.6F, 6.5F);
            head.side(side, RUST, 5.2F, -4.4F, 1.8F, 2.5F, 6.6F, 2.2F);
            head.side(side, COPPER, 5.3F, 1.9F, -2.4F, 2.4F, 2, 5.5F);
            head.side(side, BRASS, 5.4F, 0.1F, -3.9F, 2, 3, 1.8F);
        }
        head.attach(root, "head", 0, 6.4F, -8);
    }

    /** 将山羊与模型关联 */
    public static void register() {
        AnimalView.register("chime_ram", ChimeRamModel::new, 0.53F, 4);
    }

    /** 察觉危险时仰头露出发亮的铃芯 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        if (state.bright) {
            head.xRot = -0.22F;
        }
    }
}
