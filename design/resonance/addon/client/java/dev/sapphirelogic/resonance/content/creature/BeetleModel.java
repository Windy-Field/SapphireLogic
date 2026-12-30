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

/** 铜背甲虫有六条分节腿，背甲中线在停驻时亮起 */
public final class BeetleModel extends EntityModel<Appearance> {
    private final ModelPart[] left = new ModelPart[3];
    private final ModelPart[] right = new ModelPart[3];
    private final ModelPart feelers;

    /** 记住三个足对与触角的转动支点 */
    public BeetleModel() {
        super(shape());
        for (int pair = 0; pair < 3; pair = pair + 1) {
            left[pair] = root().getChild("left" + pair);
            right[pair] = root().getChild("right" + pair);
        }
        feelers = root().getChild("feelers");
    }

    /** 三段弧形铜甲环抱深色的腹部 */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks shell = new Blocks();
        shell.box(INK, -5, 17, -4, 10, 4.5F, 12);
        shell.box(SEAM, -0.75F, 13.95F, -4.1F, 1.5F, 3.2F, 12.3F);
        for (int sign : new int[]{-1, 1}) {
            for (int band = 0; band < 3; band = band + 1) {
                int z = band * 4 - 4;
                int top = 14;
                if (band != 1) {
                    top = 15;
                }
                shell.side(sign, COPPER, 0.76F, top, z, 3.6F, 4.2F, 3.8F);
                shell.side(sign, BRASS, 0.77F, top - 0.1F, z, 3.3F, 0.2F, 0.8F);
                shell.side(sign, RUST, 4.2F, top + 1, z, 1.45F, 19.5F - top, 3.8F);
                shell.side(sign, OXIDE, 5.57F, 18.5F, z, 0.15F, 1.5F, 2.4F);
                shell.side(sign, MINT, 5.58F, 17.4F, z + 1, 0.15F, 1.1F, 1.2F);
            }
        }
        shell.attach(root, "shell", 0, 0, 0);
        face(root);
        for (int pair = 0; pair < 3; pair = pair + 1) {
            leg(root, "left" + pair, 1, pair);
            leg(root, "right" + pair, -1, pair);
        }
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 触角、两颗浅色小牙和琥珀色的眼睛都朝向负 Z */
    private static void face(PartDefinition root) {
        Blocks head = new Blocks();
        Blocks feelers = new Blocks();
        head.box(NAVY, -4, 16, -8, 8, 5.5F, 4.5F);
        for (int sign : new int[]{-1, 1}) {
            head.side(sign, GOLD, 1.7F, 17.8F, -8.13F, 1.5F, 1.6F, 0.3F);
            head.side(sign, LIGHT, 1.8F, 17.9F, -8.23F, 0.72F, 1.2F, 0.2F);
            head.side(sign, SAND, 1.5F, 20.25F, -10, 1.1F, 1.1F, 2.2F);
            head.side(sign, IVORY, 1.4F, 21.3F, -10, 1.2F, 1.3F, 1.2F);
            feelers.side(sign, BRONZE, 2, -2, -1, 1, 2.4F, 1);
            feelers.side(sign, RUST, 2.9F, -3, -2, 1.8F, 1.1F, 1.6F);
            feelers.side(sign, BRASS, 4.2F, -4, -2.4F, 1.5F, 1.5F, 1.6F);
        }
        head.attach(root, "head", 0, 0, 0);
        feelers.attach(root, "feelers", 0, 16, -6);
    }

    /** 腿从腹部向外伸出，前后足分别朝前后展开 */
    private static void leg(PartDefinition root, String name, int sign, int pair) {
        Blocks foot = new Blocks();
        foot.side(sign, BRONZE, 0, -0.8F, -0.9F, 3, 1.5F, 1.8F);
        foot.side(sign, COPPER, 2.4F, -0.4F, -0.95F, 1.5F, 2.1F, 1.9F);
        foot.side(sign, INK, 3.2F, 1.4F, -0.8F, 1.3F, 2.6F, 1.6F);
        foot.attach(root, name, 4 * sign, 20, pair * 4 - 3);
    }

    /** 注册地面阴影和甲壳的最低亮度 */
    public static void register() {
        AnimalView.register("copperback", BeetleModel::new, 0.4F, 5);
    }

    /** 前后足和对侧中足组成一组，停下后足尖着地 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float speed = Math.min(1, state.walkAnimationSpeed * 1.8F);
        if (state.bright) {
            speed = 0;
        }
        float stride = (float) Math.sin(state.walkAnimationPos * 1.4F) * speed;
        for (int pair = 0; pair < 3; pair = pair + 1) {
            float spread = (1 - pair) * 0.42F;
            left[pair].yRot = spread + stride * 0.4F;
            right[pair].yRot = -spread + stride * 0.4F;
            left[pair].zRot = Math.min(0, stride) * 0.25F;
            right[pair].zRot = Math.max(0, stride) * 0.25F;
            stride = -stride;
        }
        feelers.xRot = (float) Math.cos(state.ageInTicks * 0.19) * 0.12F;
    }
}
