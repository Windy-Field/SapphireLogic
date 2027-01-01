package dev.sapphirelogic.resonance.tools.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

/** 切角警戒线和带尾翼的爆破弹都用立体场景绘制，关闭粒子仍然可见 */
final class BlastShape implements SubmitNodeCollector.CustomGeometryRenderer {
    private static final int EDGE = 0xFFFF912F;
    private static final int HOT = 0xFFFF5137;
    private static final int SHADOW = 0xE13C1B17;
    private static final int WHITE = 0xFFFFF5BF;
    private static final int BLUE = 0xFF62E8FF;
    private static final int[] SIDES = {-1, 1};
    private static final double OUTER = ListenerVolley.REACH;
    private static final double STEP = ListenerVolley.CORNER;
    private static final double THICKNESS = 0.12;
    private static final double GUIDANCE_RISE = 0.024;
    private static final double ARROW_RISE = 0.008;
    private final Vec3 origin;
    private final BlastFloor floor;
    private final Vec3 aim;
    private final boolean guided;
    private final Vec3 camera;
    private final double time;
    private final boolean emergency;

    /** 保存发射时的原点，弹道不会被转身或镜头移动拖走 */
    BlastShape(Vec3 origin, BlastPath path, Vec3 camera, double time, boolean emergency, boolean guided) {
        this.origin = origin;
        this.floor = path.floor();
        this.aim = path.aim(time * ListenerVolley.FLIGHT);
        this.guided = guided;
        this.camera = camera;
        this.time = Math.clamp(time, 0, 1);
        this.emergency = emergency;
    }

    /** 两边的短标尺向中央收拢，最外侧的折线始终留在伤害边界 */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        Vec3 center = ListenerVolley.center(floor.target).subtract(camera);
        int color = EDGE;
        if (guided) {
            // 青色追踪线与橙色固定线可能交叉，错开高度避免两色在交叉处闪烁
            center = center.add(0, GUIDANCE_RISE, 0);
            color = BLUE;
        } else if (emergency || time >= 0.72) {
            color = HOT;
        }
        for (int across : SIDES) {
            for (int along : SIDES) {
                bracket(pose, buffer, center, across, along, color);
            }
            pointers(pose, buffer, center.add(0, ARROW_RISE, 0), across);
        }
        // 追踪时准星中间留空，锁定后合拢成十字，分不清颜色也能判断
        double gap = 0;
        if (guided) {
            gap = 0.18;
        }
        for (int side : SIDES) {
            strip(pose, buffer, center, gap * side, -0.08, 0.4 * side, 0.08, color);
            double inner = Math.max(0.08, gap);
            strip(pose, buffer, center, -0.08, inner * side, 0.08, 0.4 * side, color);
        }
        projectile(pose, buffer);
    }

    /** 四角各缺一格，四条边的中点故意留空，方便看见脚下的电路 */
    private void bracket(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, int across, int along, int color) {
        double edge = across * OUTER;
        double end = along * OUTER;
        double cutX = across * STEP;
        double cutZ = along * STEP;
        double width = across * THICKNESS;
        double depth = along * THICKNESS;
        band(pose, buffer, center, edge - width, 0.55 * along, edge, cutZ, color);
        band(pose, buffer, center, cutX - width, cutZ - depth, edge, cutZ, color);
        band(pose, buffer, center, cutX - width, cutZ - depth, cutX, end, color);
        band(pose, buffer, center, 0.55 * across, end - depth, cutX, end, color);
        strip(pose, buffer, center, edge - width, 0.19 * along, edge, 0.4 * along, WHITE);
        strip(pose, buffer, center, 0.19 * across, end - depth, 0.4 * across, end, WHITE);
    }

    /** 深色底边让雪地和高亮地板上的警戒线保持可读 */
    private void band(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center,
                      double left, double back, double right, double front, int color) {
        double rim = 0.044;
        strip(pose, buffer, center.add(0, -0.012, 0), Math.min(left, right) - rim,
                Math.min(back, front) - rim, Math.max(left, right) + rim, Math.max(back, front) + rim, SHADOW);
        strip(pose, buffer, center, left, back, right, front, color);
    }

    /** 四枚像素箭头指向落点，收拢速度由服务器给出的飞行时间决定 */
    private void pointers(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, int side) {
        for (int step = 0; step < 3; step = step + 1) {
            double tail = side * (0.23 + (1 - time) * (STEP + 0.1) + step * 0.15);
            double head = tail + side * 0.15;
            double outer = 0.12 + 0.15 * step;
            double inner = Math.max(0, outer - 0.19);
            for (int sign : SIDES) {
                strip(pose, buffer, center, tail, inner * sign, head, outer * sign, WHITE);
                strip(pose, buffer, center, inner * sign, tail, outer * sign, head, WHITE);
            }
        }
    }

    /** 保持四边形朝上，避免镜像到另一侧后被背面剔除 */
    private void strip(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center,
                       double left, double back, double right, double front, int color) {
        double minX = Math.min(left, right);
        double minZ = Math.min(back, front);
        double maxX = Math.max(left, right);
        double maxZ = Math.max(back, front);
        int firstX = (int) Math.floor(minX + 0.5);
        int firstZ = (int) Math.floor(minZ + 0.5);
        for (int east = firstX; east - 0.5 < maxX; east = east + 1) {
            for (int south = firstZ; south - 0.5 < maxZ; south = south + 1) {
                if (floor.visible(east, south)) {
                    double west = Math.max(minX, east - 0.5);
                    double eastEdge = Math.min(maxX, east + 0.5);
                    double north = Math.max(minZ, south - 0.5);
                    double southEdge = Math.min(maxZ, south + 0.5);
                    vertex(pose, buffer, center.add(west, 0, north), color);
                    vertex(pose, buffer, center.add(west, 0, southEdge), color);
                    vertex(pose, buffer, center.add(eastEdge, 0, southEdge), color);
                    vertex(pose, buffer, center.add(eastEdge, 0, north), color);
                }
            }
        }
    }

    /** 沿弹道切线安装方形铜弹匣、四棱晶体弹头和尾焰 */
    private void projectile(PoseStack.Pose pose, VertexConsumer buffer) {
        Vec3 position = ListenerVolley.flight(origin, aim, time);
        Vec3 before = ListenerVolley.flight(origin, aim, time - 0.01);
        Vec3 after = ListenerVolley.flight(origin, aim, time + 0.01);
        Vec3 direction = after.subtract(before).normalize();
        Vec3 right = new Vec3(-direction.z, 0, direction.x).normalize();
        if (right.lengthSqr() < 0.01) {
            right = new Vec3(1, 0, 0);
        }
        Vec3 up = right.cross(direction).normalize();
        Vec3 front = position.subtract(camera);
        Vec3 rear = front.subtract(direction.scale(0.38));
        Vec3 tip = front.add(direction.scale(0.25));
        Vec3 plume = rear.subtract(direction.scale(0.58));
        int exhaust = BLUE;
        if (emergency) {
            exhaust = 0xFFFF1734;
        }
        int nose = WHITE;
        if (guided) {
            nose = BLUE;
        }
        int face = 0;
        for (int sign : SIDES) {
            Vec3 side = right.scale(sign * 0.18);
            for (int rise : SIDES) {
                Vec3 edge = up.scale(rise * 0.18);
                int copper = 0xFFB85520;
                if (face % 2 == 0) {
                    copper = 0xFFFFAE41;
                }
                facet(pose, buffer, front.add(side), front.add(edge), rear.add(edge), rear.add(side), copper);
                facet(pose, buffer, front.add(side), front.add(edge), tip, tip, nose);
                facet(pose, buffer, rear.add(side), rear.add(edge), plume, plume, exhaust);
                face = face + 1;
            }
        }
    }

    /** 弹头和尾焰使用两个重合的尖端顶点组成三角面 */
    private void facet(PoseStack.Pose pose, VertexConsumer buffer, Vec3 left, Vec3 right,
                       Vec3 lowerRight, Vec3 lowerLeft, int color) {
        vertex(pose, buffer, left, color);
        vertex(pose, buffer, right, color);
        vertex(pose, buffer, lowerRight, color);
        vertex(pose, buffer, lowerLeft, color);
    }

    /** 世界位置减过相机位置以后再转成浮点数，远离原点的标线也能稳定 */
    private void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 point, int color) {
        buffer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(color);
    }
}
