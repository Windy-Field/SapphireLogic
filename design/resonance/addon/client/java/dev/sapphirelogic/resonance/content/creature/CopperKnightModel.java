package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Keyframes;
import dev.sapphirelogic.resonance.tools.model.ModelSkin;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/** 举枪、盾击和触电各有不同的动作。每次攻击的预备时长直接取自骑士的战斗配置 */
public final class CopperKnightModel extends EntityModel<Appearance> {
    private static final float RUSH_ANGLE = 1.54F;
    private static final float SHIELD_LIFT = 1.75F;
    private static final int BRAKE_TICKS = 7;
    private static final int DROP_TICKS = 4;
    private final ModelPart torso;
    private final ModelPart helm;
    private final ModelPart plume;
    private final ModelPart cape;
    private final ModelPart guardArm;
    private final ModelPart shieldElbow;
    private final ModelPart shield;
    private final ModelPart spearArm;
    private final ModelPart spearElbow;
    private final ModelPart lance;
    private final ModelPart leftProng;
    private final ModelPart rightProng;
    private final ModelPart left;
    private final ModelPart right;
    private final ModelPart leftKnee;
    private final ModelPart rightKnee;

    /** 每一组零件只在建立模型时找一次，举肘时手腕和武器跟着同一根轴运动 */
    public CopperKnightModel() {
        super(KnightArmor.build());
        torso = root().getChild("torso");
        helm = torso.getChild("helm");
        plume = helm.getChild("plume");
        cape = torso.getChild("cape");
        guardArm = torso.getChild("guardArm");
        shieldElbow = guardArm.getChild("elbow");
        shield = shieldElbow.getChild("shield");
        spearArm = torso.getChild("spearArm");
        spearElbow = spearArm.getChild("elbow");
        lance = spearElbow.getChild("lance");
        leftProng = lance.getChild("prong1");
        rightProng = lance.getChild("prong-1");
        left = root().getChild("leg1");
        right = root().getChild("leg-1");
        leftKnee = left.getChild("knee");
        rightKnee = right.getChild("knee");
    }

    /** 与钟摆巨像使用同一套铜甲材质，蓝晶触电时只有导体和晶体变亮 */
    public static void register() {
        AnimalView.register("copper_knight", CopperKnightModel::new, 1.05F, 6, ModelSkin.COPPER);
    }

    /** 上身的前倾先确定双肩位置，再由各自的关节把枪尖和盾面转到攻击方向 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float aim = aim(state);
        float raise = raiseShield(state);
        float walk = (float) Math.sin(state.walkAnimationPos * 0.75F) * state.walkAnimationSpeed;
        float stagger = 0;
        if (state.bright) {
            stagger = (float) Math.sin(state.ageInTicks * 1.7F) * 0.065F;
        }
        stance(state, aim, raise, stagger);
        stride(walk, aim);
        spear(aim, stagger);
        guard(aim, raise, stagger);
        if (state.clock == Phase.WAKE) {
            brace(state.poseTime);
        } else if (state.clock == Phase.DEFEAT) {
            kneel(state.poseTime);
        }
    }

    /** 先把盾拉到胸前，双齿枪向外划弧，再把目光落到玩家身上 */
    private void brace(float age) {
        float lock = Keyframes.ease(age, 0, KnightEffects.BRACE);
        float open = Keyframes.ease(age, KnightEffects.BRACE, KnightEffects.READY);
        float release = Keyframes.ease(age, KnightEffects.READY, KnightEffects.INSTANCE.entranceTicks);
        float thrust = lock - release;
        torso.xRot = 0.07F + 0.15F * thrust;
        helm.xRot = 0.24F - 0.26F * lock + 0.15F * release;
        guardArm.xRot = -0.19F - 0.74F * thrust;
        shieldElbow.xRot = -0.74F - 0.19F * thrust;
        shield.xRot = -torso.xRot - guardArm.xRot - shieldElbow.xRot - 0.12F;
        shield.yRot = -0.42F + 0.35F * thrust;
        spearArm.zRot = 0.13F + 0.36F * (open - release);
        lance.xRot = 0.77F + 0.36F * (open - release);
        leftProng.zRot = 0.06F + 0.22F * (open - release);
        rightProng.zRot = -leftProng.zRot;
        plume.xRot = -0.15F + 0.35F * thrust;
        cape.xRot = 0.28F + 0.36F * thrust;
    }

    /** 左手先放下塔盾，右膝跟着触地，双齿枪绕腕轴向前倒下 */
    private void kneel(float age) {
        float loose = Keyframes.fall(age, 0, KnightEffects.DROP);
        float down = Keyframes.ease(age, 7, KnightEffects.KNEEL);
        float bow = Keyframes.ease(age, 12, KnightEffects.INSTANCE.defeatTicks);
        float fold = Keyframes.ease(age, 1, 22);
        float hip = 5 + 7.5F * down;
        left.y = hip;
        right.y = hip;
        torso.y = hip;
        left.xRot = -0.12F - down * 1.32F;
        leftKnee.xRot = -left.xRot;
        right.xRot = 0.09F + down * 0.26F;
        rightKnee.xRot = 0.05F + down * 1.14F;
        torso.xRot = 0.07F + bow * 0.46F;
        helm.xRot = 0.14F + bow * 0.42F;
        plume.xRot = 0.15F - bow * 0.05F;
        cape.xRot = 0.3F + down * 0.45F;
        guardArm.xRot = -0.19F - 0.44F * down;
        shieldElbow.xRot = -0.74F + 0.35F * loose;
        shield.y = 8 + loose * 4.7F - down * 4;
        shield.zRot = 0.1F + loose * 0.55F;
        shield.xRot = -torso.xRot - guardArm.xRot - shieldElbow.xRot - loose * 0.38F;
        spearArm.xRot = 0.16F - down * 0.8F;
        spearElbow.xRot = -0.79F;
        float tip = 0.21F + 1.45F * fold;
        lance.xRot = tip - torso.xRot - spearArm.xRot - spearElbow.xRot;
        lance.zRot = -0.16F + fold * 0.18F;
        leftProng.zRot = 0.06F * (1 - fold);
        rightProng.zRot = -leftProng.zRot;
    }

    /** 瞄准时逐渐压低枪头，撞停后的几刻把枪收回身边 */
    private float aim(Appearance state) {
        if (state.clock == Phase.TARGET) {
            return Math.min(1, state.poseTime / CopperKnight.WARNING);
        }
        if (state.clock == Phase.RUSH) {
            return 1;
        }
        if (state.clock == Phase.RECOVER) {
            return Math.max(0, 1 - state.poseTime / BRAKE_TICKS);
        }
        return 0;
    }

    /** 先提盾，在伤害判定前的四刻加速砸下 */
    private float raiseShield(Appearance state) {
        if (state.clock != Phase.SLAM) {
            return 0;
        }
        float peak = CopperKnight.LIFT_SHIELD - DROP_TICKS;
        if (state.poseTime <= peak) {
            return state.poseTime / peak;
        }
        float fall = (state.poseTime - peak) / DROP_TICKS;
        return Math.max(0, 1 - fall * fall);
    }

    /** 急停时披风和盔缨比重甲晚一步落下，触电撤退时身体向持盾侧倾斜 */
    private void stance(Appearance state, float aim, float raise, float stagger) {
        float lean = 0.07F + 0.25F * aim - 0.16F * raise;
        float tilt = 0;
        if (state.clock == Phase.EVADE) {
            tilt = 0.16F;
            lean = 0.2F;
        }
        torso.xRot = lean;
        torso.zRot = tilt + stagger;
        helm.xRot = 0.18F - lean * 0.62F;
        helm.zRot = -tilt + stagger;
        float sway = (float) Math.sin(state.ageInTicks * 0.18F);
        plume.xRot = -0.12F + aim * 0.36F + sway * 0.045F;
        plume.zRot = stagger * 2;
        cape.xRot = 0.28F + aim * 0.82F + sway * 0.055F;
    }

    /** 抬腿时膝盖向后收，站稳时两脚前后错开，盾下留出走位空间 */
    private void stride(float walk, float aim) {
        left.xRot = walk - 0.12F - aim * 0.15F;
        right.xRot = -walk + 0.08F + aim * 0.15F;
        left.yRot = -0.13F;
        right.yRot = 0.12F;
        leftKnee.xRot = 0.12F + Math.max(0, -walk) * 0.45F;
        rightKnee.xRot = 0.05F + Math.max(0, walk) * 0.45F;
    }

    /** 手肘向前伸时反向补偿手腕角度，冲锋中枪尖始终指向预警线 */
    private void spear(float aim, float stagger) {
        spearArm.xRot = 0.16F - aim * 0.92F;
        spearArm.yRot = -0.11F;
        spearArm.zRot = 0.13F;
        spearElbow.xRot = -0.79F - 0.27F * aim;
        float target = 0.21F + (RUSH_ANGLE - 0.21F) * aim;
        lance.xRot = target - torso.xRot - spearArm.xRot - spearElbow.xRot;
        lance.zRot = -0.18F + 0.17F * aim + stagger;
        leftProng.zRot = 0.06F + aim * 0.17F;
        rightProng.zRot = -leftProng.zRot;
    }

    /** 盾面平时朝外护住胸腹，蓄力时提到头顶，受电击时向外偏开 */
    private void guard(float aim, float raise, float stagger) {
        guardArm.xRot = -0.19F - 0.46F * aim - SHIELD_LIFT * raise;
        guardArm.zRot = -0.09F - 0.25F * raise;
        guardArm.yRot = 0.11F;
        shieldElbow.xRot = -0.74F + 0.36F * raise;
        shield.xRot = -torso.xRot - guardArm.xRot - shieldElbow.xRot - 0.12F - 0.9F * raise;
        shield.yRot = -0.42F + 0.19F * aim;
        shield.zRot = 0.1F + stagger;
        shield.yRot = shield.yRot - Math.abs(stagger) * 3.5F;
    }
}
