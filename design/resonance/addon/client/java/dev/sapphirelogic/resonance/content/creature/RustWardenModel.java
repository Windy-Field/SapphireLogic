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

/** 铜钟守卫保留荒原旧钟楼的青铜拱罩、刻线和成对钟锤 */
public final class RustWardenModel extends EntityModel<Appearance> {
    private final ModelPart left;
    private final ModelPart right;
    private final ModelPart leftArm;
    private final ModelPart rightArm;

    /** 两只钟锤分别从肩部转动 */
    public RustWardenModel() {
        super(shape());
        left = root().getChild("left");
        right = root().getChild("right");
        leftArm = root().getChild("hammerLeft");
        rightArm = root().getChild("hammerRight");
    }

    /** 铜裙下露出关节，钟罩开口中悬着发光的钟舌 */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Blocks hull = new Blocks();
        hull.box(BRONZE, -5, -2, -4, 10, 15, 8);
        hull.box(OXIDE, -5.55F, -1, -4.3F, 11.1F, 3.5F, 8.6F);
        hull.box(RUST, -4.35F, -3.45F, -3.8F, 8.7F, 2.55F, 7.6F);
        hull.box(BRASS, -2.5F, -4.6F, -2, 5, 1.3F, 4);
        hull.box(INK, -4.6F, 2.55F, -4.15F, 9.2F, 4, 0.5F);
        hull.box(GOLD, -3.15F, 3.7F, -4.43F, 6.3F, 1.25F, 0.4F);
        hull.box(TEAL, -5.6F, 6.55F, -4.5F, 11.2F, 5.5F, 9);
        hull.box(OXIDE, -6.5F, 11, -5.3F, 13, 3.25F, 10.6F);
        hull.box(BRASS, -6.65F, 13.65F, -5.46F, 13.3F, 1.2F, 10.92F);
        hull.box(COPPER, -1.45F, 7.35F, -5.1F, 2.9F, 4.2F, 0.8F);
        hull.box(AMBER, -0.9F, 8, -5.3F, 1.8F, 2.5F, 0.4F);
        for (int side : new int[]{-1, 1}) {
            hull.side(side, COPPER, 4.3F, 2.2F, -4.35F, 1.2F, 4.6F, 8.7F);
            hull.side(side, BRASS, 2.9F, 7.3F, -4.65F, 0.8F, 2.8F, 0.5F);
            hull.side(side, MINT, 3.45F, 11.2F, -5.45F, 1.45F, 1.3F, 0.3F);
        }
        hull.attach(root, "hull", 0, 0, 0);
        support(root, "left", "hammerLeft", 1);
        support(root, "right", "hammerRight", -1);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 腿长和锤臂左右相同，锤头用铜箍包边 */
    private static void support(PartDefinition root, String legName, String handName, int side) {
        Blocks foot = new Blocks();
        foot.box(BRONZE, -1.7F, 0, -1.7F, 3.4F, 7, 3.4F);
        foot.box(COPPER, -2, 4.5F, -2, 4, 2, 4);
        foot.box(TEAL, -2.25F, 6, -3.3F, 4.5F, 4, 6);
        foot.attach(root, legName, side * 3.5F, 14, 0);
        Blocks hammer = new Blocks();
        hammer.box(OXIDE, -2.15F, -2, -2, 4.3F, 5, 4);
        hammer.box(BRONZE, -1, 3, -1, 2, 6, 2);
        hammer.box(RUST, -2.4F, 8, -3.5F, 4.8F, 5.5F, 7);
        hammer.box(BRASS, -2.6F, 11, -3.7F, 5.2F, 1.4F, 7.4F);
        hammer.attach(root, handName, side * 8.7F, 6, 0);
    }

    /** 注册旧钟楼守卫 */
    public static void register() {
        AnimalView.register("rust_warden", RustWardenModel::new, 0.57F, 4);
    }

    /** 警示期间双锤同时抬起，攻击结束后放下 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float swing = (float) Math.cos(state.walkAnimationPos * 0.62) * state.walkAnimationSpeed;
        left.xRot = swing;
        right.xRot = -swing;
        if (state.bright) {
            leftArm.xRot = -2.2F;
            rightArm.xRot = -2.2F;
        } else {
            leftArm.xRot = -0.1F - swing * 0.4F;
            rightArm.xRot = -0.1F + swing * 0.4F;
        }
    }
}
