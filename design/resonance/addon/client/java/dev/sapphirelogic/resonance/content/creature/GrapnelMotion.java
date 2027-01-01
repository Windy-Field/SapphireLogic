package dev.sapphirelogic.resonance.content.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import dev.sapphirelogic.resonance.tools.model.Keyframes;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 单侧腕部的瞄准、放缆、扣合与收绳。两边同刻发射，各自按命中结果返回 */
final class GrapnelMotion {
    private static final float GRIP_HEIGHT = 1.03F;
    private static final float STANDOFF = 0.39F;
    private static final float RIM_LIFT = 0.85F;
    private static final float WRIST_GAP = 2.05F;
    private static final float CLOSE_TICKS = 4;
    private static final float FOOT_HEIGHT = 1.501F;
    private final int side;
    private final ModelPart body;
    private final ModelPart arm;
    private final ModelPart beam;
    private final ModelPart strut;
    private final ModelPart runner;
    private final ModelPart guide;
    private final ModelPart head;
    private final ModelPart rotor;
    private final ModelPart pin;
    private final ModelPart line;
    private final ModelPart rope;
    private final ModelPart[] links = new ModelPart[ListenerGrapnel.FINGERS];
    private final ModelPart[] talons = new ModelPart[ListenerGrapnel.FINGERS];
    private final ModelPart[] clamps = new ModelPart[ListenerGrapnel.CLAMPS];

    /** 装配时找好关节，动画里只更新位置、角度和可见性 */
    GrapnelMotion(ModelPart body, int side) {
        this.side = side;
        this.body = body;
        arm = body.getChild("claw" + side);
        beam = body.getChild("beam" + side);
        strut = body.getChild("strut" + side);
        runner = strut.getChild("runner");
        guide = arm.getChild("guide");
        head = guide.getChild("head");
        rotor = head.getChild("rotor");
        pin = rotor.getChild("pin");
        line = guide.getChild("line");
        rope = line.getChild("rope");
        for (int index = 0; index < links.length; index = index + 1) {
            ModelPart socket = rotor.getChild("socket" + index);
            links[index] = socket.getChild("link");
            talons[index] = links[index].getChild("talon");
        }
        for (int index = 0; index < clamps.length; index = index + 1) {
            clamps[index] = line.getChild("clamp" + index);
        }
    }

    /** 待机时爪头停在发射座上，开甲给核心让路，抛钩前两腕一起抬起 */
    void move(ListenerView.Pose pose, float rest, float slide, float kick) {
        float age = pose.age;
        int release = RescueHook.STRIKE;
        if (pose.gripSide == side) {
            release = pose.releaseAt;
        }
        float finish = release + RescueHook.REEL_TICKS;
        float ready = 0;
        if (pose.phase == Phase.DODGE) {
            ready = Keyframes.ease(age, RescueHook.AIM - RescueHook.WINDUP, RescueHook.AIM);
            ready = ready - Keyframes.ease(age, finish - 3, finish + 4);
        }
        // 腕座在前腿之前滑动，伏下时不再向后缩进膝盖
        arm.xRot = 0.31F - 0.14F * rest - 0.3F * ready - 0.09F * slide + 0.07F * kick;
        arm.yRot = -side * (0.025F + 0.61F * slide - 0.105F * ready);
        arm.z = arm.z - 0.67F * ready - 1.8F * rest - 0.86F * slide;
        arm.x = arm.x + side * 2.6F * slide;
        clearDeck(pose, rest);
        suspend();
        float spread = 0.22F * slide;
        if (pose.phase == Phase.DODGE && age >= RescueHook.AIM && age < finish) {
            Vec3 target = pose.leftHook;
            if (side == RescueHook.RIGHT) {
                target = pose.rightHook;
            }
            if (target.lengthSqr() > 0.001) {
                cast(pose, target, release);
                return;
            }
        }
        // 发射前先张开三指，让抬腕本身就能传达即将抛钩的动作
        float relax = Keyframes.ease(age, RescueHook.AIM, RescueHook.AIM + 6);
        spread = spread + 0.48F * ready * (1 - relax);
        fingers(spread);
        cable(0, false);
    }

    /** 靠站前提腕越过铜边，机身开甲抬高后再放平。退回中线时逐渐降回常态 */
    private void clearDeck(ListenerView.Pose pose, float rest) {
        float near = 1;
        if (pose.phase == Phase.APPROACH) {
            near = Keyframes.ease(pose.age, 0, 6);
        } else if (pose.phase == Phase.DODGE) {
            near = 1 - Keyframes.ease(pose.closing, 11, 23);
        } else if (pose.phase != Phase.OPEN && pose.phase != Phase.DISTRESS && pose.phase != Phase.REPLY
                && pose.phase != Phase.RESCUED && pose.phase != Phase.DEFEAT) {
            return;
        }
        float lowered = Keyframes.ease(body.y, 6.55F, 9.95F);
        float tilt = -0.11F - 0.41F * lowered;
        arm.xRot = arm.xRot + near * (tilt - arm.xRot);
        arm.y = arm.y - near * (0.82F + 1.95F * lowered);
        // 停机下沉时把腕座折向侧面，让出正前方的站台
        float fold = Keyframes.ease(rest, 0, 0.35F);
        arm.yRot = arm.yRot + (-side * 1.66F - arm.yRot) * fold;
    }

    /** 按腕座中心的实际位置伸缩承重梁，钢爪外翻时连接件不会悬空 */
    private void suspend() {
        float reach = ListenerGrapnel.ANCHOR * (float) Math.cos(arm.xRot);
        strut.x = arm.x - reach * (float) Math.sin(arm.yRot);
        strut.z = arm.z - reach * (float) Math.cos(arm.yRot);
        float height = arm.y + ListenerGrapnel.ANCHOR * (float) Math.sin(arm.xRot);
        runner.yScale = (height - strut.y) / ListenerGrapnel.STRUT_LENGTH;
        float across = strut.x - beam.x;
        float along = strut.z - beam.z;
        beam.yRot = (float) Math.atan2(-across, -along);
        beam.zScale = (float) Math.hypot(across, along) / ListenerGrapnel.RAIL_LENGTH;
    }

    /** 以实际腕轴为起点瞄准。收绳时爪头减速入座，爪指先张开再收拢 */
    private void cast(ListenerView.Pose pose, Vec3 target, int release) {
        float age = pose.age;
        float finish = release + RescueHook.REEL_TICKS;
        float travel = Math.clamp((age - RescueHook.AIM) / RescueHook.FLIGHT, 0, 1);
        float rewind = Keyframes.ease(age, release, finish);
        float part = travel - rewind;
        float extension = position(pose, target, part);
        // 只让夹爪绕自己的轴转动，避免转动时把瞄准点甩偏
        rotor.zRot = side * 0.32F * part;
        float open = 0.48F + 0.52F * Keyframes.ease(age, RescueHook.AIM, RescueHook.AIM + 5);
        open = open - Keyframes.ease(age, RescueHook.STRIKE - CLOSE_TICKS, RescueHook.STRIKE);
        if (release > RescueHook.STRIKE) {
            float loosen = Keyframes.ease(age, release, release + 3) - Keyframes.ease(age, release + 3, finish);
            open = open + 0.56F * loosen;
        }
        fingers(open);
        boolean holding = age >= RescueHook.STRIKE && age < release;
        cable(extension, holding);
        if (holding) {
            tighten(age);
        }
    }

    /** 钩头朝向玩家，钢缆朝向钩头尾套，允许爪尖越过高台后单独向前扣合 */
    private float position(ListenerView.Pose pose, Vec3 target, float part) {
        float high = Keyframes.ease((float) target.y, 5, 8);
        float close = 1 - Keyframes.ease((float) target.horizontalDistance(), 6, 8);
        float flank = close * (1 - high);
        Vec3 facing = approach(pose, target, flank);
        float reach = ListenerGrapnel.REACH * pose.scale / 16;
        Vec3 contact = target.add(0, GRIP_HEIGHT, 0).subtract(facing.scale(STANDOFF + 0.16F * flank));
        Vec3 tail = contact.subtract(facing.scale(reach));
        Matrix4f inverse = wristFrame();
        Vector3f socket = wristPoint(pose, tail, inverse);
        Vector3f front = wristPoint(pose, contact, inverse);
        front.sub(socket);
        socket.mul(part);

        clearRim(socket, pose.scale, part, high, close);
        clearWrist(socket, pose.scale, part, flank);
        head.x = socket.x;
        head.y = socket.y;
        head.z = socket.z;
        // 近身回扣的转角更大，先让销轴离开发射座再转到侧面
        float turn = Keyframes.ease(part, 0, 0.3F + 0.22F * flank);
        head.yRot = turn * (float) Math.atan2(-front.x, -front.z);
        float swing = Keyframes.ease(part, 0.16F, 0.46F) - Keyframes.ease(part, 0.74F, 1);
        head.xRot = turn * (float) Math.atan2(front.y, Math.hypot(front.x, front.z)) - high * swing * 1.22F;
        line.yRot = (float) Math.atan2(-socket.x, -socket.z);
        line.xRot = (float) Math.atan2(socket.y, Math.hypot(socket.x, socket.z));
        return socket.length();
    }

    /** 仰射时绕过竖向滑柱再抬到桥面上方，长距离斜射时减少外摆以免碰到桥底 */
    private void clearRim(Vector3f socket, float scale, float part, float high, float close) {
        float outward = Keyframes.ease(part, 0.04F, 0.29F) - Keyframes.ease(part, 0.51F, 0.95F);
        float avoid = Keyframes.ease(part, 0.13F, 0.245F) - Keyframes.ease(part, 0.755F, 0.87F);
        socket.x = socket.x + side * high * close * outward * WRIST_GAP * 16 / scale;
        socket.z = socket.z + high * avoid * RIM_LIFT * 16 / scale;
    }

    /** 贴身时先推出导槽，再转向玩家，回收时绕开肩膀重新对准槽口 */
    private void clearWrist(Vector3f socket, float scale, float part, float flank) {
        float depart = Keyframes.ease(part, 0, 0.14F) - Keyframes.ease(part, 0.27F, 0.54F);
        float separate = Keyframes.ease(part, 0.37F, 0.74F) - Keyframes.ease(part, 0.78F, 1);
        socket.x = socket.x + side * flank * separate * 0.68F * 16 / scale;
        socket.z = socket.z - flank * depart * 0.68F * 16 / scale;
    }

    /** 玩家被拉近时改从同侧接触，尾套和钢缆就不会挤进胸前的发报锤 */
    private Vec3 approach(ListenerView.Pose pose, Vec3 target, float flank) {
        Vec3 forward = new Vec3(target.x, 0, target.z).normalize();
        Vec3 across = new Vec3(forward.z, 0, -forward.x);
        Vec3 offset = across.scale(-side * 0.83 * flank);
        Vec3 straight = forward.add(offset).normalize();
        // 贴着前脚向外拦截时从腿外侧回扣，尾套不能穿过小腿的液压缸
        double yaw = Math.toRadians(pose.bodyRot);
        Vec3 outside = new Vec3(Math.cos(yaw) * side, 0, Math.sin(yaw) * side);
        float turn = Keyframes.ease((float) forward.dot(outside), 0.18F, 0.56F) * flank;
        return straight.lerp(outside.scale(-1), turn).normalize();
    }

    /** 先撤销悬架倾斜和手臂转动，取得当前腕座的局部坐标系 */
    private Matrix4f wristFrame() {
        PoseStack frame = new PoseStack();
        body.translateAndRotate(frame);
        arm.translateAndRotate(frame);
        guide.translateAndRotate(frame);
        return new Matrix4f(frame.last().pose()).invert();
    }

    /** 把相对机身的世界坐标转回腕座中的模型坐标 */
    private Vector3f wristPoint(ListenerView.Pose pose, Vec3 target, Matrix4f inverse) {
        double yaw = Math.toRadians(pose.bodyRot);
        double cosine = Math.cos(yaw);
        double sine = Math.sin(yaw);
        float across = (float) (target.x * cosine + target.z * sine) / pose.scale;
        float along = (float) (target.x * sine - target.z * cosine) / pose.scale;
        float height = FOOT_HEIGHT - (float) target.y / pose.scale;
        Vector3f point = new Vector3f(across, height, along);
        inverse.transformPosition(point);
        return point.mul(16);
    }

    /** 铜臂先向外送，钢制指尖始终向内扣，合拢时三指之间仍有缝隙 */
    private void fingers(float open) {
        for (int index = 0; index < links.length; index = index + 1) {
            links[index].xRot = 0.25F + 0.36F * open;
            talons[index].xRot = -0.51F - 0.13F * open;
        }
    }

    /** 铜箍跟着爪头逐节出绳，只画爪头和发射座之间的实体钢缆 */
    private void cable(float extension, boolean holding) {
        rope.visible = extension > 0.1F;
        // 钢缆尾端藏入卷扬机，避免刚离座时和爪头的尾套共面
        rope.zScale = extension + rope.z;
        for (int index = 0; index < clamps.length; index = index + 1) {
            ModelPart clamp = clamps[index];
            float released = extension - (index + 1) * ListenerGrapnel.PITCH;
            clamp.visible = released > 0.5F;
            clamp.z = -released;
            if (holding) {
                clamp.zRot = 0.7854F;
            }
        }
    }

    /** 钩爪加力时收紧腕部并让蓝晶销向前顶出，静音也能看到两次伤害的节拍 */
    private void tighten(float age) {
        float cycle = (age - RescueHook.STRIKE) % RescueHook.PULSE_TICKS;
        float pressure = Keyframes.ease(cycle, RescueHook.PULSE_TICKS - 5, RescueHook.PULSE_TICKS - 2);
        pressure = pressure - Keyframes.ease(cycle, RescueHook.PULSE_TICKS - 2, RescueHook.PULSE_TICKS);
        pin.z = -2 - 0.33F * pressure;
        rotor.zRot = rotor.zRot + side * pressure * 0.17F;
    }
}
