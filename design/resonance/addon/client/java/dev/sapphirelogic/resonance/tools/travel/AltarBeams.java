package dev.sapphirelogic.resonance.tools.travel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

/** 以相机为原点提交发光四边形，光芯、边缘和沿线流动的亮斑共用一套朝向 */
final class AltarBeams implements SubmitNodeCollector.CustomGeometryRenderer {
    private static final int[] SIGNS = {-1, 1};
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final double[] RIBS = {-0.23, -0.085, -0.035, 0.035, 0.085, 0.23};
    private static final int FADE = 0x002061FF;
    private static final int BLUE = 0x752477FF;
    private static final int WHITE = 0xF7B3FAFF;
    private static final int[] COLORS = {FADE, BLUE, WHITE, WHITE, BLUE, FADE};
    private final Vec3 center;
    private final int radius;
    private final double height;
    private final double age;
    private final double scale;
    private final Vec3 focus;

    /** 在玩家头顶上方汇聚，避免第一人称视野被中心光点盖住 */
    AltarBeams(Vec3 center, int radius, double height, int beats, double age) {
        this.center = center;
        this.radius = radius;
        this.height = height;
        this.age = Math.max(0.0, age);
        double size = Math.min(1.0, radius / 2.0);
        double pulse = 0.05 * Math.sin(age * 0.45);
        scale = size * (0.78 + 0.12 * beats + pulse);
        double rise = 3.32 + Math.sin(age * 0.16) * 0.10;
        focus = center.add(0.0, rise, 0.0);
    }

    /** 四角同步点亮，光束抵达中心后才出现竖直晶芒 */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        double progress = Math.min(1.0, age / 8.0);
        for (int east : SIGNS) {
            for (int south : SIGNS) {
                Vec3 tip = center.add(east * radius, height, south * radius);
                shaft(pose, buffer, tip, tip.lerp(focus, progress));
            }
        }
        if (progress >= 1.0) {
            // 近距离站在门芯上时避开眼睛，旁观者能看见光从汇聚点落向门芯
            if (center.lengthSqr() > 16) {
                shaft(pose, buffer, focus, center.add(0.0, 0.55, 0.0));
            }
            glint(pose, buffer);
        }
    }

    /** 用相机到光轴的垂线确定宽度，侧看、俯视和移动时不产生重叠的背面 */
    private void shaft(PoseStack.Pose pose, VertexConsumer buffer, Vec3 source, Vec3 end) {
        Vec3 normal = end.subtract(source).cross(source.scale(-1)).normalize();
        if (normal.lengthSqr() < 0.01) {
            return;
        }
        // 发光强度从白色光芯向外逐渐变淡，相邻的面只共边，避免视角变化时闪烁
        Vec3 edge = normal.scale(scale);
        double phase = age % 18.0 / 18.0;
        Vec3 pulse = source.lerp(end, phase);
        Vec3 wider = edge.scale(1.0 + Math.sin(phase * Math.PI) * 0.55);
        band(pose, buffer, source, pulse, edge, wider);
        band(pose, buffer, pulse, end, wider, edge);
    }

    /** 起点和终点共用同一组截面，沿线流过的亮斑只改变截面宽度 */
    private void band(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 end,
                      Vec3 startWidth, Vec3 endWidth) {
        for (int index = 1; index < RIBS.length; index = index + 1) {
            double outer = RIBS[index];
            double inner = RIBS[index - 1];
            vertex(pose, buffer, start.add(startWidth.scale(outer)), COLORS[index]);
            vertex(pose, buffer, end.add(endWidth.scale(outer)), COLORS[index]);
            vertex(pose, buffer, end.add(endWidth.scale(inner)), COLORS[index - 1]);
            vertex(pose, buffer, start.add(startWidth.scale(inner)), COLORS[index - 1]);
        }
    }

    /** 汇聚点由四个尖角拼成，中央亮、边缘透明 */
    private void glint(PoseStack.Pose pose, VertexConsumer buffer) {
        Vec3 toward = focus.scale(-1).normalize();
        Vec3 right = UP.cross(toward).normalize();
        if (right.lengthSqr() < 0.01) {
            right = EAST;
        }
        Vec3 up = toward.cross(right).normalize();
        Vec3 across = right.scale(0.54 * scale);
        Vec3 vertical = up.scale(0.95 * scale);
        Vec3[] tips = {across, vertical, across.scale(-1), vertical.scale(-1)};
        for (int index = 0; index < tips.length; index = index + 1) {
            Vec3 start = tips[index];
            Vec3 end = tips[(index + 1) % tips.length];
            vertex(pose, buffer, focus, WHITE);
            vertex(pose, buffer, focus.add(start), FADE);
            vertex(pose, buffer, focus.add(start.add(end).scale(0.23)), BLUE);
            vertex(pose, buffer, focus.add(end), FADE);
        }
    }

    /** 坐标已扣除相机位置，最后一步才转换为渲染使用的浮点数 */
    private void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 point, int color) {
        buffer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(color);
    }
}
