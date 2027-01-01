package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 两套镜像卷扬机共用这份图纸，爪头从腕座直接滑出，发射和收回都用同一个模型 */
final class ListenerGrapnel {
    static final int FINGERS = 3;
    static final float REACH = 4.55F;
    static final int CLAMPS = 24;
    static final float PITCH = 4.2F;
    static final float RAIL_HEIGHT = -7.25F;
    static final float RAIL_LENGTH = 10;
    static final float STRUT_LENGTH = 5;
    static final float ANCHOR = 3.32F;
    private static final int[] SIDES = ListenerFrame.SIDES;

    /** 机臂用两道黄铜滑轨托住发射座，左右两侧装上朝外的方形轴盖 */
    static void mount(PartDefinition body, int side) {
        suspension(body, side);
        Blocks arm = Blocks.layered();
        arm.box(INK, -1.6F, -1.25F, -6, 3.2F, 2.5F, 2.38F);
        for (int edge : SIDES) {
            arm.box(BRASS, edge * 1.15F - 0.34F, -0.95F, -6, 0.68F, 1.9F, 2.53F);
        }
        arm.box(OXIDE, -1.7F, -1.6F, -5.4F, 3.4F, 1.2F, 2.13F);
        arm.box(COPPER, -1.9F, -1.75F, -6.7F, 3.8F, 3.5F, 2);
        arm.box(INDIGO, -1.7F, -1.36F, -7.1F, 3.4F, 2.72F, 1.3F);
        arm.box(EYE, -1.09F, -1.1F, -7.23F, 2.18F, 2.2F, 0.58F);
        arm.side(side, BRONZE, 1.47F, -1.04F, -5.31F, 0.72F, 2.08F, 2.08F);
        arm.side(side, BRASS, 2.06F, -0.73F, -5F, 0.4F, 1.46F, 1.46F);
        arm.side(side, INK, 2.38F, -0.39F, -4.66F, 0.22F, 0.78F, 0.78F);
        for (int edge : SIDES) {
            arm.box(LIGHTNING, edge * 1.38F - 0.15F, -0.77F, -7.26F, 0.3F, 1.54F, 0.28F);
        }
        PartDefinition wrist = arm.attach(body, "claw" + side, side * 8.65F, -1.25F, -9.55F);
        PartDefinition guide = new Blocks().attach(wrist, "guide", 0, 0, -7.26F);
        PartDefinition line = new Blocks().attach(guide, "line", 0, 0, 0);
        cable(line);
        head(guide, side);
    }

    /** 两缸从肩甲上方跨过前膝，竖向滑柱在手腕正上方接入发射座 */
    private static void suspension(PartDefinition body, int side) {
        float column = side * 11.3F;
        Blocks socket = Blocks.layered();
        socket.box(BRONZE, -0.85F, -0.63F, -0.87F, 1.7F, 5.18F, 1.52F);
        socket.box(COPPER, -1.12F, -0.66F, -1.28F, 2.24F, 1.47F, 1.91F);
        socket.box(INK, -0.67F, -0.85F, -0.85F, 1.34F, 0.34F, 1.16F);
        socket.attach(body, "bracket" + side, column, RAIL_HEIGHT, -4.06F);
        Blocks rails = Blocks.layered();
        for (int edge : SIDES) {
            float shaft = edge * 0.51F;
            rails.box(INDIGO, shaft - 0.31F, -0.31F, -RAIL_LENGTH, 0.62F, 0.62F, RAIL_LENGTH);
            rails.box(TEAL, shaft - 0.46F, -0.49F, -6.4F, 0.92F, 0.98F, 5.7F);
            rails.box(BRASS, shaft - 0.48F, -0.54F, -6.64F, 0.96F, 1.08F, 0.62F);
        }
        rails.attach(body, "beam" + side, column, RAIL_HEIGHT, -4.06F);
        // 轴盖的高度固定，只有下方的伸缩柱改变长度，防止轴盖与横梁贴面
        Blocks cap = new Blocks();
        cap.box(COPPER, -1.04F, -0.72F, -0.87F, 2.08F, 1.51F, 1.74F);
        PartDefinition post = cap.attach(body, "strut" + side, 0, RAIL_HEIGHT, 0);
        Blocks drop = Blocks.layered();
        drop.box(TEAL, -0.71F, -0.17F, -0.59F, 1.42F, STRUT_LENGTH, 1.18F);
        drop.box(GOLD, -0.32F, 0.63F, -0.7F, 0.64F, 2.65F, 0.27F);
        drop.box(BRONZE, -0.94F, 2.93F, -0.89F, 1.88F, 1.57F, 1.78F);
        drop.attach(post, "runner", 0, 0, 0);
    }

    /** 收窄的尾套、分层铜座和发光的蓝晶销都跟随爪头转动 */
    private static void head(PartDefinition guide, int side) {
        Blocks hub = Blocks.layered();
        hub.box(INK, -0.47F, -0.47F, -0.66F, 0.94F, 0.94F, 0.83F);
        hub.box(BRASS, -0.61F, -0.61F, -0.84F, 1.22F, 1.22F, 0.44F);
        hub.box(TEAL, -0.79F, -0.79F, -1.56F, 1.58F, 1.58F, 0.92F);
        hub.box(COPPER, -0.69F, -0.69F, -1.83F, 1.38F, 1.38F, 0.46F);
        hub.box(NAVY, -0.56F, -0.56F, -2.07F, 1.12F, 1.12F, 0.51F);
        PartDefinition carrier = new Blocks().attach(guide, "head", 0, 0, 0);
        PartDefinition head = hub.attach(carrier, "rotor", 0, 0, 0);
        Blocks lock = Blocks.layered();
        lock.box(GOLD, -0.46F, -0.46F, -0.18F, 0.92F, 0.92F, 0.38F);
        lock.box(INK, -0.37F, -0.37F, -0.31F, 0.74F, 0.74F, 0.25F);
        lock.box(SKY, -0.28F, -0.28F, -0.46F, 0.56F, 0.56F, 0.24F);
        lock.box(ICE, -0.14F, -0.14F, -0.58F, 0.28F, 0.28F, 0.2F);
        lock.attach(head, "pin", 0, 0, -2, 0.7854F);
        for (int index = 0; index < FINGERS; index = index + 1) {
            // 外侧一指作拇指，另两指从内侧的上方和下方合拢
            double turn = index * 2 * Math.PI / FINGERS;
            float roll = (float) (side * (turn - Math.PI / 2));
            PartDefinition mount = new Blocks().attach(head, "socket" + index, 0, 0, 0, roll);
            finger(mount);
        }
    }

    /** 每指由一根带销轴的铜臂、一段折回来的钢爪和内扣的爪尖组成 */
    private static void finger(PartDefinition mount) {
        Blocks joint = Blocks.layered();
        joint.box(BRONZE, -0.43F, 0.53F, -1.47F, 0.86F, 0.69F, 0.9F);
        joint.box(INDIGO, -0.53F, 0.8F, -1.28F, 1.06F, 0.59F, 0.59F);
        for (int edge : SIDES) {
            joint.side(edge, BRASS, 0.47F, 0.88F, -1.2F, 0.18F, 0.43F, 0.43F);
            joint.side(edge, INK, 0.6F, 0.99F, -1.09F, 0.12F, 0.21F, 0.21F);
        }
        joint.attach(mount, "axle", 0, 0, 0);
        Blocks link = Blocks.layered();
        link.box(INK, -0.34F, -0.26F, -1.99F, 0.68F, 0.59F, 2.19F);
        link.box(COPPER, -0.38F, 0.04F, -1.67F, 0.76F, 0.41F, 1.28F);
        link.box(GOLD, -0.25F, 0.37F, -1.54F, 0.5F, 0.19F, 0.87F);
        link.box(BRASS, -0.47F, -0.27F, -2.14F, 0.94F, 0.61F, 0.62F);
        link.box(INDIGO, -0.55F, -0.14F, -2.02F, 1.1F, 0.35F, 0.37F);
        PartDefinition knuckle = link.attach(mount, "link", 0, 1.08F, -0.98F);
        Blocks talon = Blocks.layered();
        talon.box(INDIGO, -0.31F, -0.25F, -1.22F, 0.62F, 0.54F, 1.41F);
        talon.box(LILAC, -0.21F, 0.11F, -1.11F, 0.42F, 0.26F, 0.84F);
        talon.box(BRONZE, -0.36F, -0.29F, -1.27F, 0.72F, 0.62F, 0.35F);
        PartDefinition bend = talon.attach(knuckle, "talon", 0, 0.04F, -1.83F);
        Blocks tooth = Blocks.layered();
        tooth.box(IVORY, -0.25F, -0.19F, -0.69F, 0.5F, 0.41F, 0.84F);
        tooth.box(BRASS, -0.15F, -0.3F, -0.87F, 0.3F, 0.32F, 0.45F);
        tooth.attach(bend, "tooth", 0, 0, -1.1F, -0.69F, 0, 0);
    }

    /** 钢缆沿出绳方向伸长，铜箍按固定间距通过导槽 */
    private static void cable(PartDefinition guide) {
        Blocks rope = new Blocks();
        rope.box(INDIGO, -0.15F, -0.15F, -1, 0.3F, 0.3F, 1);
        rope.attach(guide, "rope", 0, 0, 0.36F, 0.7854F);
        for (int index = 0; index < CLAMPS; index = index + 1) {
            Blocks clamp = Blocks.layered();
            clamp.box(BRONZE, -0.24F, -0.24F, -0.28F, 0.48F, 0.48F, 0.56F);
            clamp.box(BRASS, -0.27F, -0.27F, -0.12F, 0.54F, 0.54F, 0.24F);
            clamp.attach(guide, "clamp" + index, 0, 0, 0);
        }
    }
}
