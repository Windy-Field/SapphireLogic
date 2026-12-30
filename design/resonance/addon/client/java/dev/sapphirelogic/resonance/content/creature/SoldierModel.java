package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Blocks;
import dev.sapphirelogic.resonance.tools.model.ModelSkin;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 发条兵戴着铜盔，头顶有一把能转动的上弦钥匙，双臂末端是蓝晶电叉 */
public final class SoldierModel extends EntityModel<Appearance> {
    private final ModelPart helmet;
    private final ModelPart key;
    private final ModelPart leftFoot;
    private final ModelPart rightFoot;
    private final ModelPart leftFork;
    private final ModelPart rightFork;

    /** 将钥匙装在头盔上，让它在士兵转头时一起转动 */
    public SoldierModel() {
        super(shape());
        helmet = root().getChild("helmet");
        key = helmet.getChild("key");
        leftFoot = root().getChild("leftFoot");
        rightFoot = root().getChild("rightFoot");
        leftFork = root().getChild("leftFork");
        rightFork = root().getChild("rightFork");
    }

    /** 头盔比胸甲略宽，腿和手臂都从护甲下方的转轴起步 */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        helmet(root);
        Blocks chest = new Blocks();
        chest.box(BRONZE, -3.3F, 9.6F, -2.5F, 6.6F, 8, 5);
        chest.box(TEAL, -4, 11.3F, -3, 8, 4.6F, 6);
        chest.box(COPPER, -3.6F, 16.4F, -2.8F, 7.2F, 1.4F, 5.6F);
        chest.box(BRASS, -1.8F, 11.7F, -3.5F, 3.6F, 3.6F, 0.6F);
        chest.box(INK, -1.4F, 12.1F, -3.7F, 2.8F, 2.8F, 0.5F);
        chest.box(SEAM, -0.85F, 12.65F, -3.95F, 1.7F, 1.7F, 0.4F);
        chest.box(COPPER, -2.5F, 11.9F, 2.95F, 5, 3.4F, 0.7F);
        for (int side : new int[]{-1, 1}) {
            chest.side(side, GOLD, 2.9F, 12.3F, -3.2F, 0.6F, 2.4F, 0.4F);
            chest.side(side, BRONZE, 0.6F, 12.4F, 3.5F, 0.9F, 2.4F, 0.4F);
        }
        chest.attach(root, "chest", 0, 0, 0);
        limbs(root, 1, "leftFoot", "leftFork");
        limbs(root, -1, "rightFoot", "rightFork");
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 窄眼藏在深色面罩里，钥匙两端各留一个方孔 */
    private static void helmet(PartDefinition root) {
        Blocks mask = new Blocks();
        mask.box(COPPER, -4, -5.9F, -3.25F, 8, 6, 6.5F);
        mask.box(OXIDE, -4.35F, -6.45F, -3.6F, 8.7F, 1.6F, 7.2F);
        mask.box(BRASS, -4.55F, -5, -3.9F, 9.1F, 0.8F, 7.8F);
        mask.box(INK, -4.08F, -4.2F, -3.45F, 8.16F, 3.2F, 6.9F);
        mask.box(RUST, -3.45F, -1.3F, -3.6F, 6.9F, 1.4F, 7.2F);
        Blocks spring = new Blocks();
        spring.box(BRONZE, -0.6F, -1.55F, -0.6F, 1.2F, 1.6F, 1.2F);
        spring.box(BRASS, -3.65F, -3.95F, -0.55F, 7.3F, 0.85F, 1.1F);
        spring.box(BRASS, -3.65F, -1.95F, -0.55F, 7.3F, 0.85F, 1.1F);
        spring.box(GOLD, -0.6F, -3.2F, -0.62F, 1.2F, 1.4F, 1.24F);
        for (int side : new int[]{-1, 1}) {
            mask.side(side, ICE, 0.85F, -3.35F, -3.56F, 1.6F, 1.4F, 0.4F);
            mask.side(side, BRONZE, 4, -4, -1.6F, 0.75F, 3.1F, 3.2F);
            mask.side(side, BRASS, 4.7F, -3.25F, -0.8F, 0.55F, 1.6F, 1.6F);
            spring.side(side, GOLD, 2.9F, -3.15F, -0.55F, 0.85F, 1.3F, 1.1F);
        }
        PartDefinition helmet = mask.attach(root, "helmet", 0, 10.7F, 0);
        spring.attach(helmet, "key", 0, -6.4F, 0);
    }

    /** 一对短靴撑住机身，绕组下方分成两支独立的电极 */
    private static void limbs(PartDefinition root, int side, String footName, String forkName) {
        Blocks foot = new Blocks();
        foot.box(INK, -1.2F, 0, -1.1F, 2.4F, 4.5F, 2.2F);
        foot.box(COPPER, -1.5F, 1.5F, -1.6F, 3, 2.1F, 3.2F);
        foot.box(TEAL, -1.75F, 3.5F, -2.7F, 3.5F, 2.4F, 4.5F);
        foot.box(BRONZE, -1.8F, 5.8F, -2.8F, 3.6F, 0.8F, 4.7F);
        foot.attach(root, footName, side * 2.1F, 17.4F, 0);
        Blocks fork = new Blocks();
        fork.box(COPPER, -1.75F, -1.4F, -1.9F, 3.5F, 3.4F, 3.8F);
        fork.box(INK, -1, 1.7F, -1, 2, 3.4F, 2);
        fork.box(OXIDE, -1.45F, 4, -1.55F, 2.9F, 2.3F, 3.1F);
        fork.box(BRASS, -1.55F, 5.6F, -1.7F, 3.1F, 1, 3.4F);
        for (int prong : new int[]{-1, 1}) {
            fork.box(SEAM, -0.55F, 6.4F, prong - 0.5F, 1.1F, 2.5F, 1);
            fork.box(ICE, -0.5F, 8.8F, prong - 0.45F, 1, 0.8F, 0.9F);
        }
        fork.attach(root, forkName, side * 5.75F, 12.4F, 0);
    }

    /** 铜甲沿用巨像的材质，蓄力时胸口和电极一起发亮 */
    public static void register() {
        AnimalView.register("clockwork_soldier", SoldierModel::new, 0.38F, 5, ModelSkin.COPPER);
    }

    /** 行走时双臂交替摆动，临近放电时停步举叉，钥匙也会转快 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float stride = (float) Math.sin(state.walkAnimationPos * 0.82F) * state.walkAnimationSpeed;
        helmet.yRot = (float) Math.toRadians(state.yRot);
        helmet.xRot = (float) Math.toRadians(state.xRot) * 0.35F;
        key.yRot = state.walkAnimationPos * 0.24F;
        float raise = -0.24F;
        if (state.bright) {
            stride = 0;
            raise = -1.55F;
            key.yRot = key.yRot + state.ageInTicks * 0.45F;
        }
        leftFoot.xRot = stride;
        rightFoot.xRot = -stride;
        leftFork.xRot = raise - stride * 0.5F;
        rightFork.xRot = raise + stride * 0.5F;
    }
}
