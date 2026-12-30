package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** 飞鸟的翅根、颈部和尾羽围绕各自关节转动，身体根据升降速度俯仰 */
public abstract class WingedModel extends EntityModel<Appearance> {
    protected final ModelPart body;
    protected final ModelPart head;
    protected final ModelPart tail;
    private final ModelPart left;
    private final ModelPart right;

    /** 物种只需提交按相同关节命名的模型 */
    protected WingedModel(MeshDefinition mesh) {
        super(LayerDefinition.create(mesh, 256, 256).bakeRoot());
        body = root().getChild("body");
        head = body.getChild("head");
        tail = body.getChild("tail");
        left = body.getChild("left");
        right = body.getChild("right");
    }

    /** 抬升时仰头，快速下落时让躯干和尾羽一起向下俯冲 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        body.xRot = (float) Math.clamp(-state.climb * 1.65, -0.42, 0.95);
        head.yRot = (float) Math.toRadians(state.yRot * 0.45);
        tail.xRot = 0.12F + 0.09F * (float) Math.sin(state.ageInTicks * 0.19);
    }

    /** 左右两翼绕肩部反向摆动，弧度正值表示左翼下压 */
    protected void spread(float angle) {
        left.zRot = angle;
        right.zRot = -angle;
    }
}
