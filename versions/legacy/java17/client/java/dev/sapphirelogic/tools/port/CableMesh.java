package dev.sapphirelogic.tools.port;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sapphirelogic.tools.wire.SapphireDustAppearance;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 高亮框与带贴图的线路使用不同的渲染方式 */
final class CableMesh {
    static final int PREVIEW = 0xFF7FAFCD;
    private static final double CONTACT_SIZE = 0.195;
    private static final double TERMINAL_SIZE = 0.09;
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

    /** 端子只在中心画小接点，为四边的收发箭头留出位置 */
    void contact(Vec3 point, BlockState state, int color) {
        double size = CONTACT_SIZE;
        if (state.getBlock() instanceof SwitchableSocket) {
            size = TERMINAL_SIZE;
        }
        dust.node(point, CablePath.normal(state), color, size);
    }

    /** 接地段使用原版粉末贴图，只有没有支撑面的部分使用立体线 */
    void draw(CablePath path, int width, int color) {
        List<CablePath.Part> parts = path.parts;
        List<Vec3> bends = path.bends;
        for (int index = 0; index < parts.size(); index = index + 1) {
            CablePath.Part part = parts.get(index);
            if (part.normal == null) {
                boolean first = index == 0 || parts.get(index - 1).normal != null;
                boolean last = index == parts.size() - 1 || parts.get(index + 1).normal != null;
                braid.draw(part.from, part.to, width, color, first, last);
            } else {
                dust.trace(part.from, part.to, part.normal, color, width);
            }
        }
        for (Vec3 point : bends) {
            dust.node(point, Direction.UP, color, 0.19);
        }
    }

    /** 用一条细亮线标出即将剪断的分支 */
    void highlight(CablePath path, int color) {
        for (CablePath.Part part : path.parts) {
            Direction normal = part.normal;
            if (normal == null) {
                normal = Direction.UP;
            }
            Vec3 from = part.from.add(Vec3.atLowerCornerOf(normal.getNormal()).scale(0.035));
            Vec3 to = part.to.add(Vec3.atLowerCornerOf(normal.getNormal()).scale(0.035));
            segment(from, to, 0.016, color);
        }
    }

    /** 选框贴着实际安装面，墙上和天花板上的插口也能对齐 */
    void focus(Vec3 point, Direction normal, int color) {
        Vec3 center = point.add(Vec3.atLowerCornerOf(normal.getNormal()).scale(0.04));
        double size = 0.105;
        Vec3 right = new Vec3(size, 0, 0);
        Vec3 down = new Vec3(0, 0, size);
        if (normal.getAxis().isHorizontal()) {
            Direction side = normal.getClockWise();
            right = new Vec3(side.getStepX() * size, 0, side.getStepZ() * size);
            down = new Vec3(0, size, 0);
        }
        Vec3 leftEdge = center.subtract(right);
        Vec3 rightEdge = center.add(right);
        Vec3 topEdge = center.subtract(down);
        Vec3 bottomEdge = center.add(down);
        segment(leftEdge.subtract(down), leftEdge.add(down), 0.012, color);
        segment(rightEdge.subtract(down), rightEdge.add(down), 0.012, color);
        segment(topEdge.subtract(right), topEdge.add(right), 0.012, color);
        segment(bottomEdge.subtract(right), bottomEdge.add(right), 0.012, color);
    }

    /** 渲染阶段只读取已准备好的几何，不再访问世界 */
    void render(PoseStack.Pose pose, VertexConsumer buffer) {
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
                int brightness = Math.round(255 * LIGHT[index]);
                int tint = ARGB32.color(255, brightness, brightness, brightness);
                int shade = ARGB32.multiply(color, tint);
                for (int point : FACES[index]) {
                    float east = x[point % 2];
                    float high = y[point / 4];
                    float south = z[point / 2 % 2];
                    buffer.vertex(pose.pose(), east, high, south).color(shade);
                    buffer.endVertex();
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
