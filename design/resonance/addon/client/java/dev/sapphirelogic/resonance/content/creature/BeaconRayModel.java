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

/** 逐光鳐的胸鳍从肩部向外逐段起伏，两条浅色斑带从头鳍延伸到翼尖 */
public final class BeaconRayModel extends EntityModel<Appearance> {
    private final ModelPart body;
    private final ModelPart left;
    private final ModelPart right;
    private final ModelPart tail;

    /** 外鳍挂在内鳍上，尾尖跟着尾根转动 */
    public BeaconRayModel() {
        super(shape());
        body = root().getChild("body");
        left = body.getChild("left");
        right = body.getChild("right");
        tail = body.getChild("tail");
    }

    /** 深色背甲和浅色腹面之间露出两道金纹，双眼朝向身体前方 */
    private static ModelPart shape() {
        MeshDefinition mesh = new MeshDefinition();
        Blocks ray = new Blocks();
        ray.box(NAVY, -5, -2, -7, 10, 4, 12);
        ray.box(IVORY, -4.5F, 1, -6.6F, 9, 1.7F, 13);
        ray.box(TEAL, -4, -2.65F, -4, 8, 1.7F, 11);
        ray.box(COBALT, -3, -1.6F, 4, 6, 3, 6);
        ray.box(SKY, -1, -2.95F, -2, 2, 0.55F, 5);
        ray.box(ICE, -0.6F, -3.1F, 0, 1.2F, 0.45F, 2);
        for (int side : new int[]{-1, 1}) {
            ray.side(side, OXIDE, 3, -1.8F, -10, 2, 2, 5);
            ray.side(side, ICE, 3.5F, -1.95F, -11, 1.3F, 1.8F, 2.5F);
            ray.side(side, EYE, 2.6F, -1.85F, -7.55F, 1.8F, 1.9F, 2);
            ray.side(side, LIGHT, 3.2F, -1.7F, -7.65F, 0.8F, 0.8F, 0.4F);
            ray.side(side, GOLD, 4.6F, 0.4F, -6, 0.75F, 1, 9);
            ray.side(side, ICE, 2, -2.85F, -3, 1, 0.45F, 3);
            ray.side(side, SEAM, 2.25F, -2.8F, 3, 1.3F, 0.45F, 2);
        }
        var body = ray.attach(mesh.getRoot(), "body", 0, 19.5F, 0);
        fin(body, "left", 1);
        fin(body, "right", -1);
        Blocks tail = new Blocks();
        tail.box(TEAL, -1.3F, -1, 0, 2.6F, 2, 7);
        tail.box(GOLD, -1.45F, -1.1F, 4, 2.9F, 2.2F, 1.1F);
        var joint = tail.attach(body, "tail", 0, 0, 9);
        Blocks tip = new Blocks();
        tip.box(SKY, -0.65F, -0.65F, 0, 1.3F, 1.3F, 7);
        tip.box(ICE, -1.1F, -0.9F, 6, 2.2F, 1.8F, 3);
        tip.attach(joint, "tip", 0, 0, 6.5F);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    /** 越靠近翼尖，胸鳍的前缘越向后收，边缘保留一圈浅蓝色斑纹 */
    private static void fin(PartDefinition body, String name, int side) {
        Blocks base = new Blocks();
        base.side(side, NAVY, 0, -1.1F, -5, 4, 2.4F, 11);
        base.side(side, TEAL, 4, -0.8F, -3, 4, 1.7F, 9);
        base.side(side, ICE, 0, -1.2F, -5, 4, 0.6F, 1.3F);
        base.side(side, SEAM, 4, -0.95F, -3, 4, 0.7F, 1.4F);
        base.side(side, SKY, 1, -1.2F, 1, 1.6F, 0.55F, 2);
        base.side(side, ICE, 5, -1, 2, 1.4F, 0.65F, 1.4F);
        var joint = base.attach(body, name, side * 4.7F, 0, 0);
        Blocks tip = new Blocks();
        tip.side(side, COBALT, 0, -0.65F, -1, 4, 1.3F, 7);
        tip.side(side, SKY, 4, -0.45F, 1, 3, 0.9F, 5);
        tip.side(side, ICE, 7, -0.38F, 3, 2.5F, 0.76F, 3);
        tip.side(side, MINT, 0, -0.75F, -1, 4, 0.55F, 1.5F);
        tip.attach(joint, "tip", side * 8, 0, 0);
    }

    /** 夜色下也能辨认浅蓝色的鳍缘 */
    public static void register() {
        AnimalView.register("beacon_ray", BeaconRayModel::new, 0.45F, 7);
    }

    /** 翼尖比鳍根晚半拍，转向时尾巴延迟摆动 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float phase = state.ageInTicks * 0.19F;
        float spread = 0.38F;
        if (state.bright) {
            spread = 0.54F;
        }
        body.y = 19.5F + (float) Math.cos(phase) * 0.5F;
        body.xRot = state.climb * -0.9F;
        left.zRot = (float) Math.sin(phase) * spread;
        right.zRot = -left.zRot;
        left.getChild("tip").zRot = (float) Math.sin(phase - 1.05F) * 0.48F;
        right.getChild("tip").zRot = -left.getChild("tip").zRot;
        tail.yRot = (float) Math.sin(phase * 0.6F) * 0.32F;
        tail.getChild("tip").yRot = (float) Math.sin(phase * 0.6F - 0.9F) * 0.4F;
    }
}
