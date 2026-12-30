package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Blocks;
import dev.sapphirelogic.resonance.tools.model.StrideModel;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 苇尾獭有浅色下巴、圆耳和宽扁长尾，背上有两道芦苇色条纹 */
public final class ReedOtterModel extends StrideModel {
    /** 短腿和尾巴从身体下侧伸出 */
    public ReedOtterModel() {
        super(shape());
    }

    /** 长背和分节的扁尾贴近地面 */
    private static MeshDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks body = new Blocks();
        body.box(CHESTNUT, -4.1F, 15.5F, -6.2F, 8.2F, 6.2F, 13);
        body.box(SAND, -3.7F, 20.9F, -6.5F, 7.4F, 1.3F, 12);
        for (int side : new int[]{-1, 1}) {
            body.side(side, HONEY, 2, 15.4F, -3, 1.2F, 0.3F, 8);
            body.side(side, OXIDE, 3.2F, 15.3F, 1, 0.65F, 0.3F, 5);
        }
        body.attach(root, "body", 0, 0, 0);
        Blocks tail = new Blocks();
        tail.box(CHESTNUT, -2.5F, 0, 0, 5, 3.7F, 6);
        tail.box(BRONZE, -1.8F, 1.5F, 5.8F, 3.6F, 2.5F, 5);
        tail.box(SAND, -1.25F, 2, 10.8F, 2.5F, 1.6F, 2.3F);
        tail.attach(root, "tail", 0, 18, 6);
        Blocks leg = new Blocks();
        leg.box(BRONZE, -1, 0, -1.2F, 2, 3.3F, 2.4F);
        leg.box(HOOF, -1.35F, 3.2F, -2.3F, 2.7F, 0.8F, 3.5F);
        legs(root, leg, 2.6F, 4, 4);
        face(root);
        return mesh;
    }

    /** 鼻子下的奶白色胡须分成左右两束 */
    private static void face(PartDefinition root) {
        Blocks head = new Blocks();
        head.box(CINNAMON, -4.1F, -3.4F, -5.3F, 8.2F, 6.8F, 6.2F);
        head.box(CREAM, -3.9F, 1.3F, -5.45F, 7.8F, 2.6F, 5.8F);
        for (int side : new int[]{-1, 1}) {
            head.side(side, CHESTNUT, 2.65F, -4.35F, -2.3F, 2.2F, 2.1F, 1.7F);
            head.side(side, EYE, 2.2F, -1.65F, -5.46F, 1.2F, 1.45F, 0.5F);
            head.side(side, ICE, 2.4F, -1.65F, -5.58F, 0.5F, 0.5F, 0.2F);
            head.side(side, CREAM, 0, 0, -7, 2, 1.85F, 2.2F);
            head.side(side, IVORY, 1.8F, 0.8F, -6.35F, 3.6F, 0.35F, 0.55F);
        }
        head.box(EYE, -0.86F, -0.72F, -7.3F, 1.72F, 1.25F, 0.7F);
        head.attach(root, "head", 0, 17, -5.2F);
    }

    /** 绑定苇尾獭和水边阴影 */
    public static void register() {
        AnimalView.register("reed_otter", ReedOtterModel::new, 0.37F, 4);
    }

    /** 搜寻时反复低头，尾巴保持平衡 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        if (state.bright) {
            head.xRot = 0.36F + (float) Math.sin(state.ageInTicks * 0.7) * 0.15F;
            tail.yRot = (float) Math.sin(state.ageInTicks * 0.45) * 0.46F;
        }
    }
}
