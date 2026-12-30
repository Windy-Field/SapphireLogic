package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.content.creature.ColossusView.Pose;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.model.Keyframes;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 锤柄始终沿前臂中轴。肩先提起，锤头随后跟上，砸地后由机身和肘部卸力 */
final class HammerMotion {
    private static final float GROUND = 24;
    private static final float HORIZONTAL = (float) (Math.PI / 2);
    private static final float INWARD = 0.41F;
    private static final float REST_ROLL = 0.075F;
    private static final float REST_PITCH = 0.24F;
    private static final float RAISE_ARM = 1.12F;
    private static final float RAISE_HANDLE = 1.15F;
    private static final float LIGHT_BLOW = 0.66F;
    private static final int WAKE_START = 6;
    private static final int RESTORE = 7;
    private final ModelPart engine;
    private final ModelPart shoulder;
    private final ModelPart elbow;
    private final ModelPart piston;
    private final Quaternionf upper = new Quaternionf();
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f angles = new Vector3f();
    private final Vector3f origin = new Vector3f();
    private float pull;
    private float lift;
    private float impact;

    /** 握把固定在拳心，只需要控制肩、肘和藏在上臂里的导杆 */
    HammerMotion(ModelPart engine) {
        this.engine = engine;
        shoulder = engine.getChild("hammerArm");
        elbow = shoulder.getChild("elbow");
        piston = shoulder.getChild("piston");
    }

    /** 每帧按当前节拍算姿势，暂停、跳帧和手册拖动都不会借用上一帧的角度 */
    void swing(Pose state) {
        pull = 0;
        lift = 0;
        impact = 0;
        float age = state.poseTime;
        if (state.clock == Phase.WAKE) {
            int duration = ColossusEffects.STRIKE - WAKE_START;
            strike(age - WAKE_START, duration, 1, false);
        } else if (state.clock == Phase.CIRCUIT) {
            strike(age, state.beatLength, LIGHT_BLOW, state.savedBeat == 1);
        } else if (state.clock == Phase.AIM) {
            strike(age, state.beatLength, 1, state.savedBeat == 3);
        } else if (state.clock == Phase.CHARGE && state.savedBeat != 1) {
            recover(age, LIGHT_BLOW);
        } else if (state.clock == Phase.OPEN && state.savedBeat != 3) {
            recover(age, 1);
        } else if (state.clock == Phase.DEFEAT) {
            float recoil = Keyframes.ease(age, 0, 8);
            float drop = Keyframes.fall(age, ColossusEffects.BREAK, ColossusEffects.STOP);
            pull = 0.35F * recoil * (1 - drop);
            lift = 0.26F * recoil * (1 - drop);
        }
        lean();
        poseArm();
    }

    /** 抬肩比提锤早一小段，挥落时肘先下压，锤头最后追上。已存下的一击缓缓收回 */
    private void strike(float age, int duration, float strength, boolean caught) {
        if (age > duration) {
            if (!caught) {
                recover(age - duration, strength);
            }
            return;
        }
        float time = Math.clamp(age / duration, 0, 1);
        float armDown = Keyframes.ease(time, 0.55F, 1);
        float fall = Math.max(0, (time - 0.64F) / 0.36F);
        float headDown = fall * fall;
        if (caught) {
            headDown = Keyframes.ease(time, 0.55F, 1);
        } else {
            impact = 0.7F * strength * Keyframes.ease(time, 0.77F, 1);
        }
        pull = strength * Keyframes.ease(time, 0, 0.54F) * (1 - armDown);
        lift = strength * Keyframes.ease(time, 0.1F, 0.64F) * (1 - headDown);
    }

    /** 锤头停在地面，肩甲继续下沉两刻，机身再缓慢回正 */
    private void recover(float age, float strength) {
        float pressure = 0.7F + 0.3F * Keyframes.ease(age, 0, 2);
        impact = strength * pressure * (1 - Keyframes.ease(age, 2, RESTORE));
    }

    /** 重锤抬起时肩线先后仰，落下时身体向握锤一侧前倾 */
    private void lean() {
        engine.xRot = engine.xRot - 0.09F * pull + 0.13F * impact;
        engine.zRot = engine.zRot + 0.045F * pull - 0.055F * impact;
        engine.y = engine.y - 0.45F * pull + 1.25F * impact;
    }

    /** 锤柄从肩外收向正前方，临近地面时与地面平行。手腕不会独自扭转 */
    private void poseArm() {
        rotation.rotationZYX(engine.zRot, engine.yRot, engine.xRot);
        origin.set(shoulder.x, shoulder.y, shoulder.z);
        rotation.transform(origin);
        extend(engine.y + origin.y);

        // 上臂绕肩轴略向外展，给肘部留出空间
        float spread = REST_ROLL + 0.16F * pull;
        upper.rotationZYX(spread, 0.12F * pull, -REST_PITCH - RAISE_ARM * pull);
        rotation.invert();
        rotation.mul(upper);
        turn(shoulder);

        // 前臂和锤柄朝同一方向，扣除上臂的转角后，剩余的角度由肘轴承担
        float inward = INWARD + 0.18F * lift + 0.1F * (pull - lift);
        rotation.set(upper);
        rotation.invert();
        rotation.rotateY(-inward);
        rotation.rotateX(-HORIZONTAL - RAISE_HANDLE * lift);
        turn(elbow);
    }

    /** 用肩轴到地面的高度求落地时的臂长，抬起后将导杆收回护甲 */
    private void extend(float shoulderY) {
        float elbowY = GROUND - ClockArms.STRIKING_FACE;
        float vertical = (float) (Math.cos(REST_ROLL) * Math.cos(REST_PITCH));
        float extended = (elbowY - shoulderY) / vertical;
        elbow.y = extended + (ClockArms.HAMMER_ELBOW - extended) * pull;
        piston.y = elbow.y;
    }

    /** 游戏按 Z、Y、X 的顺序旋转零件，取角时用相同的顺序 */
    private void turn(ModelPart joint) {
        rotation.getEulerAnglesZYX(angles);
        joint.setRotation(angles.x, angles.y, angles.z);
    }
}
