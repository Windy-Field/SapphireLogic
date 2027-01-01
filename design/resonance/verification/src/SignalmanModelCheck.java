package dev.sapphirelogic.resonance.check;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.content.creature.ListenerModel;
import dev.sapphirelogic.resonance.content.creature.ListenerView;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** 不启动世界即可逐刻检查报务员的真实眼灯、关节和装甲接缝 */
public final class SignalmanModelCheck {
    private static final String SOS = "10101011101110111010101";
    private static final int PERIOD = 180;
    private static final int SAMPLES_PER_TICK = 4;
    private final ListenerModel model = new ListenerModel();
    private final ModelSurfaces surfaces = new ModelSurfaces(model.root());
    private final ModelPart receiver = model.root().getChild("body").getChild("receiver");
    private final ModelPart alarm = receiver.getChild("alarm");
    private final ModelPart dots = alarm.getChild("dots");
    private final ModelPart dash = alarm.getChild("dash");

    /** 同一个模型在普通发报、求救、接回和停机之间重复切换，复查上帧灯光是否残留 */
    public static void main(String[] args) {
        SignalmanModelCheck check = new SignalmanModelCheck();
        check.lenses(check.dots, 2);
        check.lenses(check.dash, 8);
        check.signals();
        check.joints();
        check.surfaces.claws.checkBounds();
        check.hooks();
        check.ledge(0, 0, 11);
        check.ledge(5, 0, 15);
        check.ledge(8, 0, 5.83);
        check.ledge(8, 0, 8);
        check.ledge(5, 7, 15);
        check.ledge(5, -7, 15);
        check.ledge(8, 3, 8);
        check.ledge(8, -3, 8);
        check.ledge(8, 6, 8);
        check.ledge(8, -6, 8);
        check.ledge(5, 5, 8);
        check.pull(0, 11, 2.8);
        check.pull(5, 15, 4.32);
        check.pull(8, 8.54, 3.4);
        check.ledge(0, 0, 6);
        check.ledge(0, 0, 4.2);
        check.pull(0, 8, 3.3);
        check.berth(Phase.APPROACH, 42, 0);
        check.berth(Phase.OPEN, 25, 0);
        check.berth(Phase.DODGE, 24, 0);
        check.berth(Phase.DISTRESS, 65, 0);
        check.berth(Phase.DISTRESS, 65, -20);
        check.berth(Phase.DISTRESS, 65, 20);
        check.berth(Phase.REPLY, 80, 0);
        check.berth(Phase.DEFEAT, 120, 0);
        check.surfaces.finish();
    }

    /** 查看真实几何形状，不能只有灯的开关正确，前后窗的灯数和位置也要一致 */
    private void lenses(ModelPart lights, int expected) {
        LampCount counter = new LampCount(expected);
        lights.visit(new PoseStack(), counter);
        if (counter.front != expected || counter.back != expected) {
            throw new IllegalStateException("眼窗灯数不符 " + counter.front + " / " + counter.back);
        }
    }

    /** 对照独立的九个点划，检查整整两轮，包含每轮的七拍停顿 */
    private void signals() {
        if (StationSignal.SOS.cycle() != PERIOD) {
            throw new IllegalStateException("求救周期已经改变");
        }
        for (int tick = 0; tick < PERIOD * 2; tick = tick + 1) {
            ListenerView.Pose pose = pose(Phase.DISTRESS, StationSignal.SOS, tick);
            model.setupAnim(pose);
            int beat = tick % PERIOD / 6;
            boolean lit = beat < SOS.length() && SOS.charAt(beat) == '1';
            boolean longMark = lit && beat >= 6 && beat <= 16;
            if (!alarm.visible || dots.visible != (lit && !longMark) || dash.visible != longMark) {
                throw new IllegalStateException("求救眼灯错误，动作刻 " + tick);
            }
            checkBits(StationSignal.SILENT, tick);
            if (tick % 6 == 0 && tick < PERIOD) {
                surfaces.check();
            }
        }
        for (StationSignal signal : StationSignal.CALLS) {
            model.setupAnim(pose(Phase.CALL, signal, 82));
            if (alarm.visible || dots.visible || dash.visible) {
                throw new IllegalStateException("普通来报残留红眼");
            }
            checkBits(signal, 82);
            surfaces.check();
        }
        model.setupAnim(pose(Phase.DEFEAT, StationSignal.SOS, 121));
        if (dots.visible || dash.visible) {
            throw new IllegalStateException("停机后仍在发报");
        }
        System.out.println("EYES SOS cycles=2 dot=2 lamps x 6 ticks dash=8 lamps x 18 ticks gap=42 calls=D,R,U");
    }

    /** 发红光时八个普通灯芯都收起，正常来报时核对全部八位 */
    private void checkBits(StationSignal expected, int tick) {
        for (int bit = 0; bit < 8; bit = bit + 1) {
            ModelPart bulb = receiver.getChild("bit" + bit);
            if (bulb.visible != expected.lit(bit)) {
                throw new IllegalStateException("第 " + tick + " 刻普通眼灯错位 " + bit);
            }
        }
    }

    /** 静止、开合、抛钩、受损和倒下时的姿态都从客户端模型取出 */
    private void joints() {
        check(Phase.SLEEP, StationSignal.SILENT, 1);
        check(Phase.WAKE, StationSignal.SILENT, 40);
        check(Phase.CALL, StationSignal.D, 80);
        check(Phase.APPROACH, StationSignal.R, 36);
        check(Phase.OPEN, StationSignal.U, 32);
        check(Phase.DODGE, StationSignal.SILENT, 120);
        check(Phase.DISTRESS, StationSignal.SOS, PERIOD);
        check(Phase.REPLY, StationSignal.R, 90);
        check(Phase.RESCUED, StationSignal.R, 40);
        check(Phase.DEFEAT, StationSignal.SOS, 126);
    }

    /** 同时检查机械臂、液压腿和炮膛后坐，重点覆盖运动的起点和终点 */
    private void check(Phase phase, StationSignal signal, int duration) {
        for (int frame = 0; frame < duration * SAMPLES_PER_TICK; frame = frame + 1) {
            float tick = (float) frame / SAMPLES_PER_TICK;
            ListenerView.Pose pose = pose(phase, signal, tick);
            if (phase == Phase.DODGE) {
                pose.closing = tick;
            }
            if (phase == Phase.CALL) {
                pose.recoil = Math.max(0, tick - 50);
            }
            if (phase == Phase.APPROACH) {
                for (int leg = 0; leg < pose.lift.length; leg = leg + 1) {
                    double turn = tick * 0.7 + leg * Math.PI;
                    pose.lift[leg] = (float) Math.max(0, 2.3 * Math.sin(turn));
                    pose.along[leg] = pose.along[leg] + 3.5 * Math.cos(turn);
                }
            }
            model.setupAnim(pose);
            surfaces.check();
        }
    }

    /** 双钩同时落在两个独立瞄准点，两种朝向分别模拟左侧和右侧抓到人 */
    private void hooks() {
        for (int side : new int[]{RescueHook.LEFT, RescueHook.RIGHT}) {
            int start = RescueHook.AIM - 1;
            int end = RescueHook.STRIKE + RescueHook.HOLD_TICKS + RescueHook.REEL_TICKS + 1;
            for (int frame = start * SAMPLES_PER_TICK; frame <= end * SAMPLES_PER_TICK; frame = frame + 1) {
                float age = (float) frame / SAMPLES_PER_TICK;
                ListenerView.Pose state = pose(Phase.DODGE, StationSignal.SILENT, age);
                state.bodyRot = 90 * side;
                state.leftHook = new Vec3(-16 * side, 5, -2 * side);
                state.rightHook = new Vec3(-15 * side, 5, 3 * side);
                if (age >= RescueHook.STRIKE) {
                    state.gripSide = side;
                    state.releaseAt = RescueHook.STRIKE + RescueHook.HOLD_TICKS;
                }
                model.setupAnim(state);
                surfaces.check();
                checkHook(state, RescueHook.LEFT, state.leftHook);
                checkHook(state, RescueHook.RIGHT, state.rightHook);
            }
        }
        System.out.println("GRAPNEL left/right endpoints, simultaneous launch, independent release and return OK");
    }

    /** 从真实模型沿腕轴找到爪尖，反算到世界里再与服务器落点比对 */
    private void checkHook(ListenerView.Pose state, int side, Vec3 target) {
        ModelPart body = model.root().getChild("body");
        ModelPart arm = body.getChild("claw" + side);
        ModelPart guide = arm.getChild("guide");
        ModelPart head = guide.getChild("head");
        float age = state.age;
        ModelPart rope = guide.getChild("line").getChild("rope");
        if (age > RescueHook.AIM + 1 && age <= RescueHook.STRIKE && !rope.visible) {
            throw new IllegalStateException("钢缆漏绘 " + side + " " + age);
        }
        int retract = RescueHook.STRIKE;
        if (state.gripSide == side) {
            retract = state.releaseAt;
        }
        if (age >= retract + RescueHook.REEL_TICKS && head.z != 0) {
            throw new IllegalStateException("钩爪未返回腕座 " + side);
        }
        if (age < RescueHook.STRIKE || age > retract) {
            return;
        }
        PoseStack stack = new PoseStack();
        body.translateAndRotate(stack);
        arm.translateAndRotate(stack);
        guide.translateAndRotate(stack);
        head.translateAndRotate(stack);
        Vector3f point = new Vector3f(0, 0, -4.55F / 16);
        stack.last().pose().transformPosition(point);
        double facing = Math.signum(state.bodyRot);
        double height = (1.501 - point.y) * state.scale;
        Vec3 actual = new Vec3(point.z * facing * state.scale, height, point.x * facing * state.scale);
        Vec3 direction = new Vec3(target.x, 0, target.z).normalize();
        Vec3 expected = target.add(0, 1.03, 0).subtract(direction.scale(0.39));
        if (actual.distanceTo(expected) > 0.01) {
            throw new IllegalStateException("钩爪偏离目标 " + side + " " + actual + " " + target);
        }
    }

    /** 按地面、高台和近处高桥三种高度放入真实尺寸的碰撞箱，含迎面伸爪和收缆 */
    private void ledge(double rise, double across, double forward) {
        Vec3 feet = new Vec3(across, rise, forward);
        Vec3 platform = new Vec3(0, rise - 1, forward + 4.5);
        double yaw = Math.atan2(-across, forward);
        String label = rise + "/" + across;
        int finish = RescueHook.STRIKE + RescueHook.REEL_TICKS;
        for (int sample = RescueHook.AIM * SAMPLES_PER_TICK; sample <= finish * SAMPLES_PER_TICK; sample = sample + 1) {
            float age = (float) sample / SAMPLES_PER_TICK;
            ListenerView.Pose state = pose(Phase.DODGE, StationSignal.SILENT, age);
            state.bodyRot = (float) Math.toDegrees(yaw);
            state.leftHook = feet;
            state.rightHook = feet.add(3.25 * Math.cos(yaw), 0, 3.25 * Math.sin(yaw));
            if (rise == 8) {
                state.rightHook = feet.add(3.25, 0, 0);
            }
            state.gripSide = RescueHook.LEFT;
            state.releaseAt = RescueHook.STRIKE + RescueHook.HOLD_TICKS;
            model.setupAnim(state);
            surfaces.obstacle("player" + label, feet.add(0, 0.9, 0), new Vec3(0.3, 0.9, 0.3), state);
            surfaces.obstacle("floor" + label, platform, new Vec3(14, 1, 5), state);
            surfaces.check();
        }
    }

    /** 拉近目标并模拟越过台沿后的下落，检查钩头、身体和收回中的钢缆 */
    private void pull(double rise, double forward, double distance) {
        int release = RescueHook.STRIKE + RescueHook.HOLD_TICKS;
        int end = release + RescueHook.REEL_TICKS;
        for (int sample = RescueHook.STRIKE * SAMPLES_PER_TICK; sample <= end * SAMPLES_PER_TICK; sample = sample + 1) {
            float age = (float) sample / SAMPLES_PER_TICK;
            double elapsed = Math.min(RescueHook.HOLD_TICKS, age - RescueHook.STRIKE);
            double ahead = forward - distance * (1 - Math.exp(-elapsed / 5));
            double height = Math.max(0, rise + 0.22 * elapsed - 0.039 * elapsed * elapsed);
            Vec3 feet = new Vec3(0, height, ahead);
            ListenerView.Pose state = pose(Phase.DODGE, StationSignal.SILENT, age);
            state.leftHook = feet;
            state.rightHook = new Vec3(3.25, rise, forward);
            state.gripSide = RescueHook.LEFT;
            state.releaseAt = release;
            model.setupAnim(state);
            surfaces.obstacle("pull" + rise, feet.add(0, 0.9, 0), new Vec3(0.3, 0.9, 0.3), state);
            surfaces.obstacle("ground" + rise, new Vec3(0, -0.5, 6), new Vec3(10, 0.5, 10), state);
            surfaces.check();
        }
    }

    /** 靠站时机身距离五格高的铜边只有四格半，复查走近、开合和停机期间两腕的位置 */
    private void berth(Phase phase, int duration, float angle) {
        int start = 0;
        if (phase == Phase.APPROACH) {
            start = 20;
        }
        for (int sample = start; sample < duration * SAMPLES_PER_TICK; sample = sample + 1) {
            float age = (float) sample / SAMPLES_PER_TICK;
            ListenerView.Pose state = pose(phase, StationSignal.SILENT, age);
            state.bodyRot = angle;
            double gap = 4.5;
            if (phase == Phase.APPROACH) {
                gap = Math.max(gap, 14.5 - 0.32 * age);
            } else if (phase == Phase.DODGE) {
                state.closing = age;
                gap = gap + Math.max(0, (age - 4) * 0.27);
            } else if (phase == Phase.DISTRESS) {
                state.recoil = age - 41;
            }
            model.setupAnim(state);
            String label = "berth" + phase + "/" + angle;
            surfaces.obstacle(label, new Vec3(0, 4, gap + 5), new Vec3(14, 1, 5), state);
            surfaces.check();
        }
    }

    /** 手册和实机共用这个姿态对象，时间不依赖测试机器的帧率 */
    private ListenerView.Pose pose(Phase phase, StationSignal signal, float tick) {
        ListenerView.Pose pose = new ListenerView.Pose();
        pose.phase = phase;
        pose.scale = Listener.SCALE;
        pose.call = signal;
        pose.age = tick;
        pose.ageInTicks = tick;
        return pose;
    }

    /** 只计入跨过眼窗中线的红色灯座，排除眉灯和内层细灯丝 */
    private static final class LampCount implements ModelPart.Visitor {
        private final int expected;
        private int front;
        private int back;

        /** 短点每面只有两个正方形，长划每面有八盏整格灯 */
        LampCount(int expected) {
            this.expected = expected;
        }

        /** 每盏灯必须位于对应的暗格中心，两点之间要确实留有间隙 */
        @Override
        public void visit(PoseStack.Pose pose, String path, int index, ModelPart.Cube cube) {
            if (cube.minY > -0.5F || cube.maxY < 0.5F) {
                return;
            }
            int number = back;
            if (cube.minZ < 0) {
                number = front;
                front = front + 1;
            } else {
                back = back + 1;
            }
            float position = (cube.minX + cube.maxX) / 2;
            double slot = (number - (expected - 1) / 2.0) * 1.75;
            if (Math.abs(position - slot) > 0.001) {
                throw new IllegalStateException("红灯偏离眼窗 " + position);
            }
            float width = cube.maxX - cube.minX;
            float height = cube.maxY - cube.minY;
            if (width >= 1.75F || expected == 2 && Math.abs(width - height) > 0.001) {
                throw new IllegalStateException("短点形状不对或相邻灯座相交");
            }
        }
    }
}
