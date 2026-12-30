package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** 四足动物共用步态，腿长、足宽和关节间距由各自的体形决定 */
public abstract class StrideModel extends EntityModel<Appearance> {
    protected final ModelPart head;
    protected final ModelPart tail;
    protected final ModelPart[] legs = new ModelPart[4];

    /** 取出各物种约定的六个活动关节 */
    protected StrideModel(MeshDefinition mesh) {
        super(LayerDefinition.create(mesh, 256, 256).bakeRoot());
        head = root().getChild("head");
        tail = root().getChild("tail");
        for (int index = 0; index < legs.length; index = index + 1) {
            legs[index] = root().getChild("leg" + index);
        }
    }

    /** 将腿按照对角分为两组，脚底正好落在地面 */
    protected static void legs(PartDefinition root, Blocks leg, float hip, float length, float spacing) {
        leg.attach(root, "leg0", hip, 24 - length, -spacing);
        leg.attach(root, "leg1", -hip, 24 - length, spacing);
        leg.attach(root, "leg2", hip, 24 - length, spacing);
        leg.attach(root, "leg3", -hip, 24 - length, -spacing);
    }

    /** 四肢交错摆动，头跟随视线，尾巴轻摆 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        head.yRot = (float) Math.toRadians(state.yRot * 0.66);
        head.xRot = (float) Math.toRadians(state.xRot * 0.51);
        tail.yRot = (float) Math.sin(state.ageInTicks * 0.14) * 0.2F;
        float swing = (float) Math.cos(state.walkAnimationPos * 0.72) * state.walkAnimationSpeed;
        legs[0].xRot = swing;
        legs[1].xRot = swing;
        legs[2].xRot = -swing;
        legs[3].xRot = -swing;
    }
}
