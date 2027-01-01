package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.resonance.tools.model.Keyframes;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.AABB;

/** 一台机械共用一套时钟。锁扣先松开，再滑动铜甲，最后送出晶核 */
public final class ListenerModel extends EntityModel<ListenerView.Pose> {
    private static final float CLOSING = 12;
    private static final int MODEL_RADIUS = 32;
    private static final int MODEL_TOP = 40;
    private static final int FOOT_MARGIN = 2;
    private static final int[] SIDES = ListenerFrame.SIDES;
    private final ModelPart body;
    private final ModelPart receiver;
    private final ModelPart hammer;
    private final ModelPart core;
    private final ModelPart alarm;
    private final ModelPart dots;
    private final ModelPart dash;
    private final ModelPart breech;
    private final ModelPart[] bits = new ModelPart[ListenerAerial.WINDOW_COUNT];
    private final ListenerLeg[] legs = new ListenerLeg[ListenerLeg.COUNT];
    private final GrapnelMotion[] winches = new GrapnelMotion[SIDES.length];

    /** 只在模型装配时查找关节，不在每帧重建几何体 */
    public ListenerModel() {
        super(ListenerFrame.build());
        body = root().getChild("body");
        receiver = body.getChild("receiver");
        hammer = body.getChild("hammer");
        core = body.getChild("core");
        alarm = receiver.getChild("alarm");
        dots = alarm.getChild("dots");
        dash = alarm.getChild("dash");
        breech = body.getChild("breech");
        for (int index = 0; index < SIDES.length; index = index + 1) {
            winches[index] = new GrapnelMotion(body, SIDES[index]);
        }
        for (int bit = 0; bit < bits.length; bit = bit + 1) {
            bits[bit] = receiver.getChild("bit" + bit);
        }
        for (int number = 0; number < legs.length; number = number + 1) {
            legs[number] = new ListenerLeg(root(), number);
        }
    }

    /** 用模型像素表示整机转向后的最大范围，独立于服务器的移动与受击碰撞箱 */
    public static AABB visibleBounds(float scale) {
        double unit = scale / 16;
        double radius = MODEL_RADIUS * unit;
        return new AABB(-radius, -FOOT_MARGIN * unit, -radius, radius, MODEL_TOP * unit, radius);
    }

    /** 抬足与悬挂跟随机身的真实位移，收报与护甲跟随服务端的动作时刻 */
    @Override
    public void setupAnim(ListenerView.Pose pose) {
        super.setupAnim(pose);
        float rest = folded(pose);
        float clock = armorTime(pose);
        float latch = Keyframes.ease(clock, 0, 3);
        float slide = Keyframes.ease(clock, 2, 8);
        float reach = Keyframes.ease(clock, 5, Listener.OPENING);
        float kick = pulse(pose.recoil, 0, 2, 11);
        float tap = tapping(pose);
        suspension(pose, rest, reach, kick);
        chest(pose, latch, slide, reach, tap, kick);
        aerials(pose, rest, slide, tap);
        distress(pose);
        for (GrapnelMotion winch : winches) {
            winch.move(pose, rest, slide, kick);
        }
        for (int number = 0; number < legs.length; number = number + 1) {
            legs[number].place(pose.across[number], pose.along[number], pose.lift[number], body.y);
        }
    }

    /** 开启到位后停住，受击与超时都按相反顺序收回，不会突然切换到闭合姿势 */
    private float armorTime(ListenerView.Pose pose) {
        if (pose.phase == Phase.OPEN) {
            return Math.min(pose.age, Listener.OPENING);
        }
        if (pose.phase == Phase.DISTRESS) {
            return Listener.OPENING;
        }
        if (pose.phase == Phase.DEFEAT || pose.phase == Phase.REPLY) {
            return Listener.OPENING * (1 - Keyframes.ease(pose.age, 2, 28));
        }
        float shut = Math.clamp(pose.closing / CLOSING, 0, 1);
        return (1 - shut) * Listener.OPENING;
    }

    /** 唤醒先撑起机身，接回时慢慢收起触角，击败时支撑架分两段失去压力 */
    private float folded(ListenerView.Pose pose) {
        if (pose.phase == Phase.SLEEP) {
            return 1;
        }
        if (pose.phase == Phase.WAKE) {
            return 1 - Keyframes.ease(pose.age, 2, 33);
        }
        if (pose.phase == Phase.DEFEAT) {
            float sag = Keyframes.ease(pose.age, 8, 40);
            float drop = Keyframes.ease(pose.age, 43, 59);
            return sag * 0.52F + drop * 0.67F;
        }
        if (pose.phase == Phase.RESCUED) {
            return 0.63F * Keyframes.ease(pose.age, 0, 34);
        }
        return 0;
    }

    /** 承重侧轻微倾斜，走动、发射和停机时由同一副悬架吸收冲击 */
    private void suspension(ListenerView.Pose pose, float rest, float reach, float kick) {
        float lean = 0;
        float load = 0;
        for (int number = 0; number < legs.length; number = number + 1) {
            load = load + pose.lift[number];
            if (number < 3) {
                lean = lean - pose.lift[number];
            } else {
                lean = lean + pose.lift[number];
            }
        }
        float idle = (float) Math.sin(pose.ageInTicks * 0.078) * 0.09F * (1 - rest);
        body.y = body.y + rest * 3.1F - reach * 3.35F + kick * 0.65F - load * 0.046F + idle;
        body.zRot = -lean * 0.011F;
        body.xRot = 0.1F * rest - 0.125F * reach + 0.07F * kick;
        if (pose.phase == Phase.DEFEAT) {
            body.zRot = body.zRot + 0.18F * Keyframes.ease(pose.age, 15, 64);
            body.y = body.y + pulse(pose.age, 47, 59, 72) * 0.7F;
        }
    }

    /** 铜锤向下让位，两片面甲沿侧轨打开，晶体从后方伸到近战位置 */
    private void chest(ListenerView.Pose pose, float latch, float slide, float reach, float tap, float kick) {
        hammer.xRot = 1.7F * latch + tap * 0.51F * (1 - latch);
        hammer.y = hammer.y + latch * 0.8F;
        core.z = core.z - reach * 4.75F;
        core.y = core.y - reach * 0.48F;
        core.zRot = core.zRot + reach * 0.025F * (float) Math.sin(pose.ageInTicks * 0.16);
        breech.y = breech.y + 1.8F * kick;
        breech.xRot = -0.06F * kick;
        for (int side : SIDES) {
            ModelPart plate = body.getChild("plate" + side);
            plate.x = plate.x + side * (0.39F * latch + 4.45F * slide);
            plate.z = plate.z - 0.62F * latch + 1.28F * slide;
            plate.yRot = plate.yRot - side * slide * 0.39F;
            plate.zRot = side * 0.16F * slide;
            ModelPart shoulder = body.getChild("shoulder" + side);
            shoulder.zRot = shoulder.zRot - side * (0.2F * slide + 0.1F * kick);
        }
        // 开甲时格栅已经打开，炮膛后坐只能再拨动剩余的行程
        float vent = slide + kick * (1 - 0.65F * slide);
        for (int row = 0; row < 4; row = row + 1) {
            ModelPart vane = body.getChild("grille" + row);
            vane.xRot = vane.xRot - vent * 0.37F;
        }
    }

    /** 损坏从肩部传到胸甲，左侧下垂，右侧卡在外翻位置，核心始终保留在前方 */
    private void distress(ListenerView.Pose pose) {
        float broken = 0;
        if (pose.phase == Phase.DISTRESS) {
            broken = Keyframes.ease(pose.age, 0, Listener.BREAK_TICKS);
        } else if (pose.phase == Phase.DEFEAT) {
            broken = 1;
        } else if (pose.phase == Phase.REPLY) {
            broken = 1 - Keyframes.ease(pose.age, 0, 42);
        }
        float shudder = (float) Math.sin(pose.ageInTicks * 0.6) * broken;
        body.zRot = body.zRot + broken * 0.043F + shudder * 0.009F;
        core.y = core.y + shudder * 0.085F;
        for (int side : SIDES) {
            ModelPart shoulder = body.getChild("shoulder" + side);
            shoulder.y = shoulder.y + 1.1F * broken;
            shoulder.zRot = shoulder.zRot + side * 0.34F * broken;
            ModelPart wound = body.getChild("wound" + side);
            wound.visible = broken > 0;
            wound.y = wound.y + (1 - broken) * 2.6F;
            wound.zRot = side * 0.12F * (1 - broken);
            ModelPart plate = body.getChild("plate" + side);
            if (side < 0) {
                plate.y = plate.y + 2.5F * broken;
                plate.zRot = plate.zRot - 0.32F * broken;
                plate.xRot = plate.xRot + 0.26F * broken;
            } else {
                plate.yRot = plate.yRot - 0.34F * broken;
                plate.zRot = plate.zRot - 0.18F * broken;
            }
            ModelPart dish = receiver.getChild("dish" + side);
            dish.zRot = dish.zRot + shudder * 0.023F + broken * 0.16F;
        }
    }

    /** 普通来报保留八格记录，求救短点只亮中间两格，长划才亮满整排 */
    private void aerials(ListenerView.Pose pose, float rest, float slide, float tap) {
        StationSignal code = pose.call;
        int beat = (int) pose.signalTime() / code.unitTicks();
        alarm.visible = code == StationSignal.SOS;
        boolean lit = alarm.visible && pose.tapping() && code.lit(beat);
        // 看相邻拍就能认出长划的首尾，避免每个长划刚开始时先闪一个短点
        boolean sustained = code.lit(beat - 1) || code.lit(beat + 1);
        dots.visible = lit && !sustained;
        dash.visible = lit && sustained;
        for (int index = 0; index < bits.length; index = index + 1) {
            boolean sent = !pose.tapping() || index <= beat;
            bits[index].visible = !alarm.visible && sent && code.lit(index) && pose.phase != Phase.SLEEP;
        }
        receiver.xRot = rest * 0.25F - slide * 0.13F - tap * 0.042F;
        receiver.y = receiver.y - 0.66F * slide - tap * 0.14F;
        float search = (float) Math.sin(pose.ageInTicks * 0.066) * (1 - rest);
        for (int side : SIDES) {
            ModelPart dish = receiver.getChild("dish" + side);
            dish.zRot = dish.zRot + side * (rest * 0.78F - slide * 0.14F + tap * 0.04F);
            dish.yRot = dish.yRot + search * 0.15F + side * (slide * 0.29F - tap * 0.08F);
            dish.xRot = dish.xRot - rest * 0.36F - slide * 0.12F;
        }
    }

    /** 普通长划持续四拍，求救长划持续三拍，机械锤只在首尾起落 */
    private float tapping(ListenerView.Pose pose) {
        if (!pose.tapping()) {
            return 0;
        }
        int duration = pose.call.unitTicks();
        int beat = (int) pose.signalTime() / duration;
        if (!pose.call.lit(beat)) {
            return 0;
        }
        float time = pose.signalTime() - beat * duration;
        if (!pose.call.lit(beat - 1) && time < 2) {
            return Keyframes.ease(time, 0, 2);
        }
        if (!pose.call.lit(beat + 1)) {
            return 1 - Keyframes.ease(time, duration - 3, duration);
        }
        return 1;
    }

    /** 按三个关键时刻做一次有缓冲的往返运动 */
    private float pulse(float time, float start, float peak, float end) {
        return Keyframes.ease(time, start, peak) - Keyframes.ease(time, peak, end);
    }
}
