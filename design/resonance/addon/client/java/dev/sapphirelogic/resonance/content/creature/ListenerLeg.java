package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 一条支撑腿由髋轴、上臂、膝部液压缸和可调平脚掌组成 */
final class ListenerLeg {
    static final int COUNT = 6;
    private static final float UPPER = 6.8F;
    private static final float LOWER = 10.7F;
    private static final float HIP_X = 5.6F;
    private static final float HIP_Y = 3.45F;
    private static final float ANKLE = 21.75F;
    private static final float FOOT_WIDTH = 14.35F;
    private static final float FOOT_LENGTH = 10.8F;
    private final ModelPart pivot;
    private final ModelPart thigh;
    private final ModelPart knee;
    private final ModelPart foot;
    private final int side;

    /** 保存三个关节，动画每帧只改角度，不重新建立方块 */
    ListenerLeg(ModelPart root, int number) {
        side = side(number);
        pivot = root.getChild(name(side, number % 3));
        thigh = pivot.getChild("thigh");
        knee = thigh.getChild("knee");
        foot = knee.getChild("foot");
    }

    /** 先装左侧三足再装右侧三足，奇偶交错的编号正好分成两组三角支撑 */
    static void mount(PartDefinition root, int side, int index) {
        Blocks bar = Blocks.layered();
        bar.side(side, NAVY, -1, -1.4F, -1.55F, 3.1F, 2.8F, 3.1F);
        bar.side(side, GOLD, 0, -1.05F, -1.8F, 1.6F, 2.1F, 3.6F);
        bar.side(side, BRONZE, 1.2F, -0.9F, -1.2F, UPPER - 1.2F, 1.85F, 2.4F);
        bar.side(side, OXIDE, 1.55F, -1.48F, -1.4F, UPPER - 2.1F, 1.5F, 2.8F);
        bar.side(side, BRASS, 2, -1.74F, -0.52F, UPPER - 3, 0.52F, 1.04F);
        for (int edge : ListenerFrame.SIDES) {
            bar.side(side, INDIGO, 1.5F, 0.65F, edge * 1.1F - 0.26F, 5, 0.56F, 0.52F);
        }
        float row = (index - 1) * 4.7F;
        // 原版关节先摆臂再转向会让脚掌倾斜，把水平转台与竖直连杆分成两层
        Blocks bearing = new Blocks();
        bearing.box(INDIGO, -1.25F, -1, -1.25F, 2.5F, 2, 2.5F);
        PartDefinition turntable = bearing.attach(root, name(side, index), side * HIP_X, HIP_Y, row);
        PartDefinition joint = bar.attach(turntable, "thigh", 0, 0, 0);
        shin(joint, side);
    }

    /** 膝盖两侧有铜轴帽，镀亮的活塞杆从外套缸伸进脚踝 */
    private static void shin(PartDefinition thigh, int side) {
        Blocks leg = Blocks.layered();
        leg.box(INK, -1.8F, -1.55F, -1.9F, 3.6F, 3.1F, 3.8F);
        for (int edge : ListenerFrame.SIDES) {
            leg.box(COPPER, -1.4F, -1.35F, edge * 1.9F - 0.35F, 2.8F, 2.7F, 0.7F);
            leg.box(BRASS, -0.86F, -0.86F, edge * 2.27F - 0.19F, 1.72F, 1.72F, 0.38F);
            leg.box(INDIGO, -0.45F, -0.45F, edge * 2.5F - 0.16F, 0.9F, 0.9F, 0.32F);
        }
        leg.side(side, TEAL, 0.3F, -1.5F, -1.48F, 5.6F, 2.9F, 2.96F);
        leg.side(side, OXIDE, 1, -1.9F, -1.18F, 4.3F, 1.1F, 2.36F);
        leg.side(side, AMBER, 2.2F, -2, -1.21F, 0.88F, 1, 2.42F);
        leg.side(side, COPPER, 5.2F, -1.6F, -1.54F, 1.1F, 3.2F, 3.08F);
        leg.side(side, INDIGO, 6, -1, -0.9F, LOWER - 6, 2, 1.8F);
        leg.side(side, LILAC, 6.1F, -1.1F, -0.48F, LOWER - 6.5F, 0.42F, 0.96F);
        leg.side(side, RUST, 2.2F, 1.35F, -0.5F, 6, 0.7F, 1);
        leg.side(side, BRASS, 7.5F, 0.2F, -0.76F, 0.9F, 1.82F, 1.52F);
        leg.side(side, INK, LOWER - 1.6F, -1.2F, -1.35F, 2.45F, 2.4F, 2.7F);
        PartDefinition joint = leg.attach(thigh, "knee", side * UPPER, 0, 0);
        sole(joint, side);
    }

    /** 两趾前端的钢齿向外扣住地板，橡胶垫刚好接触高度 24 */
    private static void sole(PartDefinition knee, int side) {
        Blocks pad = Blocks.layered();
        pad.box(COPPER, -1.55F, -0.6F, -1.58F, 3.1F, 1.6F, 3.16F);
        pad.box(NAVY, -1.95F, 0.84F, -1.8F, 3.9F, 1.15F, 3.6F);
        pad.box(EYE, -1.85F, 1.9F, -1.7F, 3.7F, 0.35F, 3.4F);
        for (int toe : ListenerFrame.SIDES) {
            pad.side(side, INDIGO, 1.2F, 1, toe * 1.1F - 0.58F, 2.15F, 1.16F, 1.16F);
            pad.side(side, BRASS, 1.7F, 0.7F, toe * 1.1F - 0.48F, 1.15F, 0.52F, 0.96F);
        }
        pad.attach(knee, "foot", side * LOWER, 0, 0);
    }

    /** 给定脚踝目标，先转向落脚处，再由两根连杆长度计算髋轴和膝盖的夹角 */
    void place(double across, double along, double lift, double shoulderHeight) {
        pivot.y = (float) shoulderHeight + HIP_Y;
        double width = Math.max(1.6, side * across - HIP_X);
        double forward = along - pivot.z;
        double horizontal = Math.hypot(width, forward);
        double height = ANKLE - lift - pivot.y;
        double span = horizontal * horizontal + height * height;
        double cosine = (span - UPPER * UPPER - LOWER * LOWER) / (2 * UPPER * LOWER);
        // 传送或瞬间掉帧可能让上一次落脚点超过最大臂展，膝盖不能反向折断
        double bend = Math.acos(Math.clamp(cosine, -0.998, 0.998));
        double offset = Math.atan2(LOWER * Math.sin(bend), UPPER + LOWER * Math.cos(bend));
        double angle = Math.atan2(height, horizontal) - offset;
        pivot.yRot = (float) Math.atan2(-forward, width) * side;
        thigh.zRot = (float) angle * side;
        knee.zRot = (float) bend * side;
        foot.zRot = -thigh.zRot - knee.zRot;
    }

    /** 前后脚向两头张开，中脚伸向侧面 */
    static float restX(int number) {
        float span = FOOT_WIDTH;
        if (number % 3 != 1) {
            span = FOOT_WIDTH - 2.5F;
        }
        return span * side(number);
    }

    /** 前足、中足和后足对应三个不同的落脚排 */
    static float restZ(int number) {
        return (number % 3 - 1) * FOOT_LENGTH;
    }

    /** 左侧用负方向，右侧用正方向 */
    private static int side(int number) {
        if (number < 3) {
            return -1;
        }
        return 1;
    }

    /** 建模与查找共用每条腿的编号规则 */
    private static String name(int side, int index) {
        return "leg" + side + "_" + index;
    }
}
