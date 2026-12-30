package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.content.creature.ColossusView.Pose;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.model.Keyframes;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/** 摆锤到达左右端点时正好落锤。铜扣和擒纵轮只读战斗状态，客户端不另算攻击时机 */
public final class PendulumModel extends EntityModel<Pose> {
    private static final float QUARTER_TURN = (float) (Math.PI / 2);
    private static final float SWING = 0.38F;
    private static final float BELL_LIFT = 1.1F;
    private final ModelPart engine;
    private final ModelPart head;
    private final ModelPart ring;
    private final ModelPart rotor;
    private final ModelPart pointer;
    private final ModelPart pendulum;
    private final HammerMotion hammer;
    private final ModelPart bellArm;
    private final ModelPart bellElbow;
    private final ModelPart bell;
    private final ModelPart clapper;
    private final ModelPart leftPlate;
    private final ModelPart rightPlate;
    private final ModelPart leftGear;
    private final ModelPart rightGear;
    private final ModelPart leftWeight;
    private final ModelPart rightWeight;
    private final ModelPart[] locks = new ModelPart[PendulumColossus.LOCK_COUNT];

    /** 只在建立模型时查找关节，绘制时直接调整同一批零件 */
    public PendulumModel() {
        super(PendulumFrame.build());
        engine = root().getChild("engine");
        head = engine.getChild("head");
        ring = engine.getChild("ring");
        rotor = engine.getChild("rotor");
        pointer = engine.getChild("pointer");
        pendulum = engine.getChild("pendulum");
        hammer = new HammerMotion(engine);
        bellArm = engine.getChild("bellArm");
        bellElbow = bellArm.getChild("elbow");
        bell = bellElbow.getChild("bell");
        clapper = bell.getChild("clapper");
        leftPlate = engine.getChild("leftPlate");
        rightPlate = engine.getChild("rightPlate");
        leftGear = engine.getChild("leftGear");
        rightGear = engine.getChild("rightGear");
        leftWeight = engine.getChild("leftWeight");
        rightWeight = engine.getChild("rightWeight");
        for (int index = 0; index < locks.length; index = index + 1) {
            locks[index] = engine.getChild("lock" + index);
        }
    }

    /** 读到同一拍长的玩家、旁观者和手册场景看到相同动作 */
    @Override
    public void setupAnim(Pose state) {
        super.setupAnim(state);
        float part = Math.clamp(state.poseTime / state.beatLength, 0, 1);
        float time = position(state.clock, part);
        float motion = running(state);
        mechanism(time, motion);
        ringBell(state, part);
        plates(state, part);
        if (state.clock == Phase.WAKE) {
            awaken(state.poseTime);
        } else if (state.clock == Phase.DEFEAT) {
            collapse(state.poseTime, state.brokenLocks);
        } else if (state.clock == Phase.SLEEP) {
            head.xRot = 0.19F;
        } else if (state.clock == Phase.STALLED) {
            head.xRot = 0.3F * Math.min(1, state.poseTime / 4);
        } else {
            head.xRot = 0.08F + motion * 0.06F;
        }
        // 躯干前倾也会改变手腕的位置，机身转动后再求肩、肘的位置
        hammer.swing(state);
    }

    /** 上弦先抬头，再提钟、举锤。落锤时刻与脚边的铜色光环一致 */
    private void awaken(float age) {
        float wind = Keyframes.ease(age, 0, ColossusEffects.WIND);
        float release = Keyframes.ease(age, ColossusEffects.STRIKE, PendulumColossus.WAKE_TICKS);
        float bellLift = Keyframes.ease(age, 3, 17) * (1 - Keyframes.ease(age, 22, 35));
        head.xRot = 0.19F - wind * 0.34F + release * 0.29F;
        bellArm.xRot = 0.22F - bellLift * 1.36F;
        bell.xRot = -bellArm.xRot - bellElbow.xRot;
        clapper.xRot = bellLift * (float) Math.sin(age * 0.55F) * 0.72F;
        ring.zRot = 0.49F * (1 - release) * wind;
        rotor.zRot = -ring.zRot * 2;
        pointer.zRot = wind * (float) Math.TAU;
        pendulum.zRot = SWING * wind * (float) Math.cos((age - PendulumColossus.WAKE_TICKS) * Math.PI / PendulumColossus.NORMAL_BEAT);
    }

    /** 先后仰脱扣，齿轮慢慢停住，最后机身前倾，摆锤受重力垂回正中 */
    private void collapse(float age, int broken) {
        float recoil = Keyframes.ease(age, 0, 8);
        float crack = Keyframes.ease(age, 7, ColossusEffects.BREAK);
        float drop = Keyframes.fall(age, ColossusEffects.BREAK, ColossusEffects.STOP);
        float coast = Keyframes.ease(age, 0, ColossusEffects.STOP);
        float settle = Keyframes.ease(age, ColossusEffects.STOP, ColossusEffects.INSTANCE.defeatTicks);
        engine.xRot = -0.14F * recoil + 0.45F * drop - 0.06F * settle;
        engine.y = 5.3F * drop;
        head.xRot = 0.05F + 0.48F * coast;
        head.zRot = -0.17F * coast;
        ring.zRot = coast * 0.58F;
        pointer.zRot = -coast * (float) Math.PI;
        rotor.zRot = -coast * 1.75F;
        leftGear.zRot = coast * 1.75F;
        rightGear.zRot = -leftGear.zRot;
        pendulum.zRot = (1 - coast) * (float) Math.sin(age * 0.4F) * 0.52F;
        pendulum.xRot = -engine.xRot;
        leftPlate.x = 1.5F + 6.5F * crack;
        rightPlate.x = -leftPlate.x;
        leftPlate.yRot = -0.42F - 0.75F * crack;
        rightPlate.yRot = -leftPlate.yRot;
        for (int index = 0; index < locks.length; index = index + 1) {
            locks[index].visible = index >= broken && age < 4 + index * 4;
        }
        leftWeight.y = -13 + 4 * drop;
        rightWeight.y = -13 + 4 * drop;
        bellArm.zRot = -0.23F - crack * 0.28F;
        bellArm.xRot = -0.31F * crack;
        bellElbow.xRot = -0.53F - 0.65F * drop;
        bell.xRot = -engine.xRot - bellArm.xRot - bellElbow.xRot;
    }

    /** 以四拍为一圈，停摆时短针回到正上方 */
    private float position(Phase phase, float progress) {
        if (phase == Phase.CIRCUIT) {
            return progress;
        }
        if (phase == Phase.CHARGE) {
            return 1 + progress;
        }
        if (phase == Phase.AIM) {
            return 2 + progress;
        }
        if (phase == Phase.OPEN) {
            return 3 + progress;
        }
        return 0;
    }

    /** 唤醒时逐渐拉开摆幅，成功反击后摆锤回到正中 */
    private float running(Pose state) {
        if (state.clock == Phase.SLEEP || state.clock == Phase.STALLED) {
            return 0;
        }
        if (state.clock == Phase.WAKE) {
            return Math.min(1, state.poseTime / PendulumColossus.WAKE_TICKS);
        }
        if (state.clock == Phase.OPEN && state.savedBeat != 0) {
            return 1 - Math.min(1, state.poseTime / state.beatLength);
        }
        return 1;
    }

    /** 每拍摆锤走一个来回的一半，指针转四分之一圈，两侧小齿轮各让过一齿 */
    private void mechanism(float time, float motion) {
        float swing = (float) Math.cos(time * Math.PI) * motion;
        pendulum.zRot = SWING * swing;
        pointer.zRot = time * QUARTER_TURN;
        ring.zRot = (float) Math.sin(time * QUARTER_TURN) * 0.13F * motion;
        leftGear.zRot = time * (float) (Math.PI / 6);
        rightGear.zRot = -leftGear.zRot;
        rotor.zRot = -leftGear.zRot;
        leftWeight.y = -13 + 2 * swing;
        rightWeight.y = -13 - 2 * swing;
    }

    /** 第二拍摇钟，若已存下这一击就让钟舌垂回正中 */
    private void ringBell(Pose state, float part) {
        float bellHeight = 0;
        if (state.clock == Phase.CHARGE && state.savedBeat != 2) {
            bellHeight = BELL_LIFT * windup(part);
        }
        bellArm.xRot = 0.22F - bellHeight * 0.8F;
        bellArm.zRot = -0.19F;
        bellArm.yRot = 0.12F;
        bellElbow.xRot = -0.54F - bellHeight * 0.54F;
        bell.xRot = -bellArm.xRot - bellElbow.xRot + 0.12F * bellHeight;
        bell.zRot = 0.15F;
        clapper.xRot = (float) Math.sin(part * Math.TAU) * bellHeight * 0.54F;
    }

    /** 提钟占一拍的前三分之二，最后三分之一向下摇响 */
    private float windup(float part) {
        float lift = Math.min(1, part * 1.5F);
        float fall = Math.max(0, part * 3 - 2);
        return lift * (2 - lift) - fall * fall;
    }

    /** 打开的甲片露出两枚齿轮，弹掉的铜扣跨小节保持缺失 */
    private void plates(Pose state, float part) {
        float open = 0;
        if (state.clock == Phase.OPEN) {
            open = Math.min(1, part * 4);
            if (state.savedBeat == 0) {
                open = Math.min(open, (1 - part) * 4);
            }
        } else if (state.clock == Phase.STALLED) {
            // 远处没有参战玩家时服务器会暂停，客户端计时可能已经越过停摆的终点
            open = Math.clamp((PendulumColossus.STAGGER_TICKS - state.poseTime) / 5, 0, 1);
        }
        float shift = state.brokenLocks * 0.55F;
        float distance = 1.5F + shift + open * (6.5F - shift);
        leftPlate.x = distance;
        rightPlate.x = -distance;
        // 甲片收起时包住圆形摆仓，打开后贴向肋骨两侧
        leftPlate.yRot = -0.42F - 0.56F * open;
        rightPlate.yRot = -leftPlate.yRot;
        for (int index = 0; index < locks.length; index = index + 1) {
            locks[index].visible = index >= state.brokenLocks && open < 0.25F;
        }
    }
}
