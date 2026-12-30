package dev.sapphirelogic.resonance.check;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sapphirelogic.resonance.content.creature.ColossusEffects;
import dev.sapphirelogic.resonance.content.creature.ColossusView;
import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.content.creature.PendulumModel;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/** 通过游戏实际使用的关节矩阵测量金色端面的四角，不复用动画的角度公式 */
final class HammerChecks implements ModelPart.Visitor {
    private static final float GROUND = 24;
    private static final float TOLERANCE = 0.002F;
    private final PendulumModel model = new PendulumModel();
    private final ColossusView.Pose pose = new ColossusView.Pose();
    private final PoseStack stack = new PoseStack();
    private final Vector3f corner = new Vector3f();
    private final Vector3f axis = new Vector3f();
    private boolean contact;
    private int corners;
    private int frames;
    private float leftmost;
    private float rightmost = -Float.MAX_VALUE;
    private float forward = -Float.MAX_VALUE;
    private float deepest;
    private float error;

    /** 两种攻速、上弦和倒下动作都按四分之一刻取样 */
    void measure() {
        sample(Phase.SLEEP, 0, 0);
        sample(Phase.WAKE, PendulumColossus.WAKE_TICKS, ColossusEffects.STRIKE);
        for (int length : new int[]{PendulumColossus.NORMAL_BEAT, PendulumColossus.FAST_BEAT}) {
            pose.beatLength = length;
            sample(Phase.CIRCUIT, length, length);
            sample(Phase.CHARGE, length, 0);
            sample(Phase.AIM, length, length);
            sample(Phase.OPEN, length, 0);
        }
        sample(Phase.DEFEAT, ColossusEffects.INSTANCE.defeatTicks, ColossusEffects.STOP);
        System.out.println("CLOCK HAMMER frames=" + frames + " deepest=" + deepest + " contactError=" + error
                + " left=" + leftmost + " right=" + rightmost + " forward=" + forward);
        if (leftmost < -14 || rightmost > -5 || forward > -30) {
            throw new IllegalStateException("锤头没有落在巨像正前方偏左的位置");
        }
        if (!Float.isFinite(error) || !Float.isFinite(deepest) || error > TOLERANCE || deepest > GROUND + TOLERANCE) {
            throw new IllegalStateException("锤柄没有水平落下，或有零件穿入地面");
        }
    }

    /** 只访问持锤的手。每次抬起时允许端面离地，落定后要求四角全部贴地 */
    private void sample(Phase phase, int duration, int landed) {
        pose.clock = phase;
        for (int frame = 0; frame <= duration * 4; frame = frame + 1) {
            pose.poseTime = frame / 4.0F;
            contact = pose.poseTime >= landed;
            corners = 0;
            model.setupAnim(pose);
            var engine = model.root().getChild("engine");
            var shoulder = engine.getChild("hammerArm");
            var elbow = shoulder.getChild("elbow");
            stack.pushPose();
            engine.translateAndRotate(stack);
            shoulder.translateAndRotate(stack);
            elbow.translateAndRotate(stack);
            var grip = elbow.getChild("hammer");
            checkAxis(grip);
            grip.visit(stack, this);
            stack.popPose();
            if (contact && corners != 4) {
                throw new IllegalStateException("未能定位金色小锤面的四个角");
            }
            frames = frames + 1;
        }
    }

    /** 用实机矩阵比较肘到拳心、拳心到锤身两条轴线，抬臂和下落时都不能折腕 */
    private void checkAxis(ModelPart grip) {
        var forearm = stack.last().pose();
        axis.set(grip.x, grip.y, grip.z);
        forearm.transformDirection(axis);
        axis.normalize();
        stack.pushPose();
        grip.translateAndRotate(stack);
        corner.set(0, 1, 0);
        stack.last().pose().transformDirection(corner);
        stack.popPose();
        float difference = axis.distance(corner);
        if (!Float.isFinite(difference) || difference > 0.0001F) {
            throw new IllegalStateException("锤柄偏离前臂中轴 " + pose.clock + " " + pose.poseTime);
        }
    }

    /** 检查每个方体的顶点。触地时再单独核对金色端面的四个角 */
    @Override
    public void visit(PoseStack.Pose position, String path, int index, ModelPart.Cube cube) {
        var matrix = position.pose();
        if (contact) {
            error = Math.max(error, Math.abs(matrix.m11()));
        }
        // 烘焙后的顶点包含甲片分层的实际厚度，方体原始边界里没有这层偏移
        for (var face : cube.polygons) {
            for (var vertex : face.vertices()) {
                corner.set(vertex.worldX(), vertex.worldY(), vertex.worldZ());
                matrix.transformPosition(corner);
                float height = corner.y * 16;
                deepest = Math.max(deepest, height);
                if (contact && face.normal().x() > 0.99F && vertex.x() == 14) {
                    error = Math.max(error, Math.abs(height - GROUND));
                    // 记录小锤面四角，保证整个端面始终在胸口前面、中心线稍偏左
                    leftmost = Math.min(leftmost, corner.x * 16);
                    rightmost = Math.max(rightmost, corner.x * 16);
                    forward = Math.max(forward, corner.z * 16);
                    corners = corners + 1;
                }
            }
        }
    }
}
