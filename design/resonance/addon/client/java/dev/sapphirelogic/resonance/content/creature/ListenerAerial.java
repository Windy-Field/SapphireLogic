package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Blocks;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 八位收报窗和两侧折板天线，窗口每一格都有独立的遮光罩、触点与玻璃芯 */
final class ListenerAerial {
    private static final int[] SIDES = ListenerFrame.SIDES;
    // 报务员专用色表中三个独立色格分别绘制熄灭的红玻璃、亮面和灯丝
    static final int CRIMSON = 28;
    static final int SIGNAL_RED = 7;
    private static final int FILAMENT = 5;
    static final int WINDOW_COUNT = 8;
    private static final float SPACING = 1.75F;
    private static final float FRONT = -5.25F;
    private static final float BACK = 11.5F;
    private static final int[] REACH = {1, 3, 4, 4, 4, 3, 3, 2, 1};

    /** 报窗向机头前方挑出，后窗装在背包上沿，留出中间的弹匣 */
    static void mount(PartDefinition body) {
        Blocks neck = Blocks.layered();
        neck.box(INK, -5, -0.8F, -3, 10, 3, 5);
        neck.box(COPPER, -4, -1.6F, -2.5F, 8, 1, 4);
        neck.box(TEAL, -6, -2.6F, -4.5F, 12, 1.85F, 5);
        neck.box(OXIDE, -5, -3.2F, -4.1F, 10, 1, 4);
        neck.box(BRASS, -3.25F, -3.48F, -3.6F, 6.5F, 0.54F, 2.8F);
        for (int side : SIDES) {
            neck.side(side, COPPER, 4, -1.8F, -4, 3.75F, 2.6F, 4);
            neck.side(side, GOLD, 6, -2, -3.4F, 2.2F, 3, 2.5F);
            neck.side(side, RUST, 5.4F, -1.9F, -0.9F, 1.5F, 1.6F, 7.8F);
        }
        PartDefinition head = neck.attach(body, "receiver", 0, -4.7F, -3.9F);
        visor(head, -1, FRONT);
        visor(head, 1, BACK);
        alarm(head);
        for (int side : SIDES) {
            dish(head, side);
        }
        for (int bit = 0; bit < WINDOW_COUNT; bit = bit + 1) {
            float east = windowCenter(bit);
            Blocks light = Blocks.layered();
            bulb(light, east, FRONT, -1);
            bulb(light, -east, BACK, 1);
            light.attach(head, "bit" + bit, 0, 0, 0);
        }
    }

    /** 紧急发报的两种灯形共用一块深红底板，每一面都对准原来的八格眼窗 */
    private static void alarm(PartDefinition head) {
        Blocks lens = Blocks.layered();
        Blocks dots = Blocks.layered();
        Blocks dash = Blocks.layered();
        for (int side : SIDES) {
            float row = FRONT;
            if (side > 0) {
                row = BACK;
            }
            float center = row + side * 1.81F;
            lens.box(CRIMSON, -7, -1.35F, center - 0.17F, 14, 2.7F, 0.34F);
            float face = center + 0.26F * side;
            shortLights(dots, face, side);
            longLights(dash, face, side);
        }
        PartDefinition frame = lens.attach(head, "alarm", 0, 0, 0);
        dots.attach(frame, "dots", 0, 0, 0);
        dash.attach(frame, "dash", 0, 0, 0);
    }

    /** 短点只在第四格和第五格亮起两个方形灯芯，中间留一条暗缝 */
    private static void shortLights(Blocks dots, float face, int side) {
        for (int direction : SIDES) {
            float east = direction * SPACING / 2;
            dots.box(SIGNAL_RED, east - 0.68F, -0.68F, face - 0.14F, 1.36F, 1.36F, 0.28F);
            dots.box(FILAMENT, east - 0.36F, -0.36F, face + 0.17F * side - 0.08F, 0.72F, 0.72F, 0.16F);
        }
    }

    /** 长划占满整排八格，眉灯只随长划一起点亮 */
    private static void longLights(Blocks dash, float face, int side) {
        for (int bit = 0; bit < WINDOW_COUNT; bit = bit + 1) {
            float east = windowCenter(bit);
            dash.box(SIGNAL_RED, east - 0.79F, -1.27F, face - 0.14F, 1.58F, 2.54F, 0.28F);
            dash.box(FILAMENT, east - 0.68F, -0.45F, face + 0.17F * side - 0.08F, 1.36F, 0.9F, 0.16F);
        }
        float brow = face - 0.26F * side;
        dash.box(SIGNAL_RED, -6.5F, -2.32F, brow - 0.18F, 13, 0.34F, 0.36F);
    }

    /** 正常灯芯、遮光罩和求救灯都从同一条对称轴排列 */
    private static float windowCenter(int bit) {
        return (bit - (WINDOW_COUNT - 1) * 0.5F) * SPACING;
    }

    /** 从任一面读都按左到右排列，暗位也能看清分隔线 */
    private static void visor(PartDefinition head, int facing, float row) {
        Blocks frame = Blocks.layered();
        frame.box(BRONZE, -7.4F, -1.84F, -1.35F, 14.8F, 3.7F, 2.7F);
        frame.box(EYE, -7.15F, -1.55F, facing * 1.4F - 0.15F, 14.3F, 3.1F, 0.3F);
        frame.box(OXIDE, -7.6F, -2.19F, -1.45F, 15.2F, 0.64F, 2.9F);
        frame.box(BRASS, -7.25F, -1.94F, facing * 1.78F - 0.35F, 14.5F, 0.45F, 0.7F);
        frame.box(COPPER, -6.85F, 1.45F, facing * 1.45F - 0.45F, 13.7F, 0.66F, 0.9F);
        for (int bit = 0; bit < WINDOW_COUNT; bit = bit + 1) {
            float east = windowCenter(bit);
            frame.box(NAVY, east - 0.63F, -1.1F, facing * 1.56F - 0.1F, 1.26F, 2.2F, 0.2F);
            frame.box(INDIGO, east - 0.4F, 0.82F, facing * 1.69F - 0.08F, 0.8F, 0.22F, 0.16F);
        }
        for (int side : SIDES) {
            frame.side(side, GOLD, 7, -1.62F, -1.36F, 0.9F, 3.1F, 2.8F);
            frame.side(side, RUST, 7.85F, -1.2F, -0.84F, 0.9F, 2.4F, 1.68F);
        }
        frame.attach(head, "visor" + facing, 0, 0, row);
    }

    /** 深蓝晶座外包一层浅色灯丝，开启夜间补光后各位之间仍留有暗缝 */
    private static void bulb(Blocks glass, float east, float row, int facing) {
        glass.box(SKY, east - 0.72F, -1.18F, row + 1.8F * facing - 0.16F, 1.44F, 2.36F, 0.32F);
        glass.box(ICE, east - 0.45F, -0.86F, row + 2 * facing - 0.13F, 0.9F, 1.72F, 0.26F);
    }

    /** 台阶状金属反射板由窄脚撑开，中央向后凹进两格，拾音针伸到前沿外 */
    private static void dish(PartDefinition head, int side) {
        Blocks ear = Blocks.layered();
        ear.box(BRONZE, -1.5F, -2.5F, -1.4F, 3, 4.3F, 2.8F);
        ear.box(COPPER, -1, -4, -1, 2, 3, 2);
        ear.box(GOLD, -1.75F, -1.6F, -1, 3.5F, 2, 2);
        ear.box(INDIGO, -1, -10.85F, 1.1F, 2, 8.6F, 1.75F);
        for (int layer = 0; layer < REACH.length; layer = layer + 1) {
            int half = REACH[layer];
            float height = -3.3F - layer;
            float depth = (4 - half) * -0.41F;
            ear.box(OXIDE, -half, height, depth + 0.2F, 2 * half, 1, 1.6F);
            ear.box(TEAL, -half + 0.4F, height, depth - 0.1F, 2 * half - 0.8F, 1, 0.85F);
            if (half >= 3) {
                ear.box(INK, -half + 1, height, depth - 0.25F, 2 * half - 2, 1, 0.62F);
            }
            for (int edge : SIDES) {
                ear.side(edge, COPPER, half - 0.7F, height, depth - 1.3F, 1.12F, 1, 2.6F);
                ear.side(edge, BRASS, half - 0.42F, height, depth - 1.55F, 0.62F, 1, 0.8F);
                if (half == 4) {
                    ear.side(edge, NAVY, 1.65F, height, -0.85F, 1.42F, 1, 1);
                }
            }
        }
        ear.box(COPPER, -1.4F, -7.6F, -1, 2.8F, 3.12F, 1.5F);
        ear.box(BRASS, -0.85F, -7, -2, 1.7F, 2, 1.8F);
        ear.box(SKY, -0.47F, -6.5F, -3.9F, 0.94F, 1, 2.4F);
        ear.box(ICE, -0.68F, -6.75F, -4.3F, 1.36F, 1.5F, 1);
        ear.box(BRONZE, -0.53F, -13, 0.28F, 1.06F, 3.6F, 1);
        ear.box(GOLD, -0.74F, -12, 0.1F, 1.48F, 0.8F, 1.3F);
        ear.box(LIGHTNING, -0.4F, -13.8F, 0.35F, 0.8F, 1.2F, 0.8F);
        ear.attach(head, "dish" + side, side * 7.2F, 0, 2.65F, -0.25F, -side * 0.36F, side * 0.52F);
    }
}
