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

/** 灯绒蛾的前后翅有独立的转轴，眼斑从上下两侧都能看到 */
public final class MothModel extends EntityModel<Appearance> {
    // 每个字母对应一格颜色，从身体一侧向翼尖读取
    private static final String[] FRONT = {
        "           iiiii",
        "       iiibbbbbi",
        "    iiibbaaabbbi",
        "  iibbanNNNnaabi",
        " ibbabnNTTTNnabi",
        "ibbabbnNTTTNnabi",
        "ibabbbanNNNnaabi",
        "ibabbbbaaaababi",
        "ibabbbtttbbabi",
        "ibbtttbbbaabi",
        " ibbbaaaabi",
        "  iiiiii"
    };
    private static final String[] BACK = {
        "  iiiiiii",
        " ibbaaabbi",
        "ibbanNNnabi",
        "ibanNTTNnabi",
        "ibbnNTTNnabi",
        "ibabnNNnabi",
        "ibbaaabbbai",
        " ibtttbait",
        "  iibbiitt",
        "     ii bbt",
        "          tt",
        "           t"
    };
    private static final String CODES = "ibanNTt";
    private static final int[] COLORS = {IVORY, BUTTER, AMBER, NAVY, INK, MINT, OXIDE};
    private final ModelPart left;
    private final ModelPart right;
    private final ModelPart leftTail;
    private final ModelPart rightTail;

    /** 同一张翅图向两侧对称展开 */
    public MothModel() {
        super(shape());
        left = root().getChild("left");
        right = root().getChild("right");
        leftTail = root().getChild("left_tail");
        rightTail = root().getChild("right_tail");
    }

    /** 腹部有暖色环带，绒毛围绕前胸，触角上长出短绒 */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks body = new Blocks();
        body.box(SAND, -2, 18, -5, 4, 4, 10);
        body.box(CREAM, -3, 17, -4, 6, 6, 5);
        body.box(IVORY, -2.7F, 16.5F, -7, 5.4F, 4.6F, 4);
        body.box(GOLD, -2.2F, 18.5F, 1, 4.4F, 4, 4);
        body.box(LIGHT, -1.6F, 19, 5, 3.2F, 3.2F, 2);
        body.box(BUTTER, -1, 19.5F, 7, 2, 2.2F, 1.5F);
        for (int sign : new int[]{-1, 1}) {
            body.side(sign, EYE, 1.48F, 17.45F, -7.2F, 1.38F, 2.7F, 1.3F);
            body.side(sign, LIGHT, 1.6F, 17.5F, -7.32F, 0.6F, 0.7F, 0.3F);
            body.side(sign, SAND, 1, 14.5F, -6.5F, 0.8F, 2.3F, 0.8F);
            body.side(sign, AMBER, 1.7F, 13.2F, -6.5F, 1.6F, 1.5F, 0.8F);
            body.side(sign, SAND, 3, 12.2F, -6.5F, 1.6F, 1.3F, 0.8F);
            body.side(sign, IVORY, 2.45F, 18, -3, 1.2F, 2.4F, 3);
            for (int leg = 0; leg < 3; leg = leg + 1) {
                body.side(sign, BRONZE, 1.75F, 21, -4 + 2 * leg, 0.68F, 3, 0.65F);
            }
        }
        body.attach(root, "body", 0, 0, 0);
        wing(root, "left", 1, FRONT, -8, 18);
        wing(root, "right", -1, FRONT, -8, 18);
        wing(root, "left_tail", 1, BACK, 1, 18.6F);
        wing(root, "right_tail", -1, BACK, 1, 18.6F);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 合并每行相邻的同色格，减少翅膀所需的方体数量 */
    private static void wing(PartDefinition root, String name, int side, String[] rows, float z, float y) {
        Blocks wing = new Blocks();
        for (int row = 0; row < rows.length; row = row + 1) {
            String line = rows[row];
            int start = 0;
            while (start < line.length()) {
                char paint = line.charAt(start);
                int end = start + 1;
                while (end < line.length() && line.charAt(end) == paint) {
                    end = end + 1;
                }
                if (paint != ' ') {
                    int color = COLORS[CODES.indexOf(paint)];
                    wing.side(side, color, start * 0.8F, 0, row * 0.8F, (end - start) * 0.8F, 0.38F, 0.8F);
                }
                start = end;
            }
        }
        wing.attach(root, name, 1.6F * side, y, z);
    }

    /** 让灯绒蛾在夜色中保持暖色，不修改其他方块的光照 */
    public static void register() {
        AnimalView.register("lantern_moth", MothModel::new, 0.23F, 12);
    }

    /** 后翅比前翅稍晚收起，平飞时翼尖高于背部 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        double beat = state.ageInTicks * 0.73;
        left.zRot = -0.5F + (float) Math.sin(beat) * 0.64F;
        right.zRot = -left.zRot;
        leftTail.zRot = -0.45F + (float) Math.sin(beat - 0.35) * 0.53F;
        rightTail.zRot = -leftTail.zRot;
    }
}
