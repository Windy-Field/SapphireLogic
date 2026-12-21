package dev.sapphirelogic.tools.port;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sapphirelogic.tools.wire.SapphireDustAppearance;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 高亮框与带贴图的线路使用不同的渲染方式 */
final class CableMesh implements SubmitNodeCollector.CustomGeometryRenderer {
    static final int READY = 0xFF64FFC4;
    static final int DENIED = 0xFFFF605D;
    static final int FOCUS = 0xFFFFFCE0;

    private static final int BLUE = SapphireDustAppearance.OFF_COLOR;
    private static final int LIVE = SapphireDustAppearance.ON_COLOR;
    private static final int BRASS = 0xFFBC7615;
    private static final int GOLD = 0xFFFFCC45;
    final DustMesh dust;
    final BraidMesh braid;
    private final Vec3 camera;
    private final List<Box> boxes = new ArrayList<>();

    /** 在提交时就换算到相机附近，保证远处坐标也能准确对齐 */
    CableMesh(Vec3 camera) {
        this.camera = camera;
        dust = new DustMesh(camera);
        braid = new BraidMesh(dust);
    }

    /** 蓝色代表一位，金色代表四位，亮度跟随源端 */
    static int color(int width, int value) {
        if (width == Socket.BUS) {
            if (value > 0) {
                return GOLD;
            }
            return BRASS;
        }
        if (value > 0) {
            return LIVE;
        }
        return BLUE;
    }

    /** 仅给当前准星命中的触点画出亮色方框 */
    void focus(Vec3 point, int color) {
        Vec3 center = point.add(0, 0.068, 0);
        double size = 0.105;
        for (double side : new double[]{-size, size}) {
            segment(center.add(side, 0, -size), center.add(side, 0, size), 0.012, color);
            segment(center.add(-size, 0, side), center.add(size, 0, side), 0.012, color);
        }
    }


    /** 渲染阶段只读取已准备好的几何，不再访问世界 */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        for (Box box : boxes) {
            box.draw(pose, buffer);
        }
    }

    /** 线段两端留出半个线宽，让直角弯头不会断开 */
    private void segment(Vec3 start, Vec3 end, double radius, int color) {
        if (start.distanceToSqr(end) < 0.00001) {
            return;
        }
        Vec3 from = start.subtract(camera);
        Vec3 to = end.subtract(camera);
        boxes.add(new Box(from, to, radius, color));
    }

    /** 方盒的六个面沿用像素方块的明暗层次 */
    private static final class Box {
        private static final int[][] FACES = {
                {4, 6, 7, 5}, {0, 1, 3, 2}, {0, 4, 5, 1},
                {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}
        };
        private static final float[] LIGHT = {1, 0.55F, 0.86F, 0.86F, 0.7F, 0.7F};
        private final float[] x;
        private final float[] y;
        private final float[] z;
        private final int color;

        /** 按两个端点确定六个边界 */
        private Box(Vec3 from, Vec3 to, double margin, int color) {
            x = bounds(from.x, to.x, margin);
            y = bounds(from.y, to.y, margin);
            z = bounds(from.z, to.z, margin);
            this.color = color;
        }

        /** 每个顶点的编号依次记录上下面、前后面和左右面 */
        private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
            for (int index = 0; index < FACES.length; index = index + 1) {
                int shade = net.minecraft.util.ARGB.scaleRGB(color, LIGHT[index]);
                for (int point : FACES[index]) {
                    float east = x[point % 2];
                    float high = y[point / 4];
                    float south = z[point / 2 % 2];
                    buffer.addVertex(pose, east, high, south).setColor(shade);
                }
            }
        }

        /** 同一条线允许从任意方向拉出 */
        private static float[] bounds(double start, double end, double margin) {
            float low = (float) (Math.min(start, end) - margin);
            float high = (float) (Math.max(start, end) + margin);
            return new float[]{low, high};
        }
    }
}
