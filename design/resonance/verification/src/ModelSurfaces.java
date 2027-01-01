package dev.sapphirelogic.resonance.check;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sapphirelogic.resonance.content.creature.ListenerView;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 对动画变换后的可见零件做共面检查，能发现不同转轴下的相邻零件抢占同一深度 */
final class ModelSurfaces implements ModelPart.Visitor {
    // 单位是模型像素。忽略旋转产生的微小舍入误差和只有一条边相接的零件
    private static final double EPSILON = 0.001;
    private static final double MAX_NORMAL_ERROR = 0.00001;
    private static final double NEAR = 0.025;
    private final ModelPart root;
    final GrapnelClearance claws = new GrapnelClearance();
    private final List<Face> faces = new ArrayList<>();
    private final Map<String, Integer> overlaps = new TreeMap<>();
    private final Map<String, Integer> close = new TreeMap<>();
    private int frames;
    private long total;

    /** 只检查指定模型，零件的初始位置和动作由模型自身决定 */
    ModelSurfaces(ModelPart root) {
        this.root = root;
    }

    /** 添加下一帧要检查的站台或玩家碰撞箱，输入为相对于守卫脚底的世界坐标 */
    void obstacle(String name, Vec3 center, Vec3 radius, ListenerView.Pose pose) {
        double units = ModelPart.Vertex.SCALE_FACTOR / pose.scale;
        double yaw = Math.toRadians(pose.bodyRot);
        double across = center.x * Math.cos(yaw) + center.z * Math.sin(yaw);
        double along = center.x * Math.sin(yaw) - center.z * Math.cos(yaw);
        Vec3 point = new Vec3(across * units, 1.501 * 16 - center.y * units, along * units);
        claws.obstacle(name, point, radius.scale(units), yaw);
    }

    /** 按面到原点的距离排序，只比较同一薄层内的矩形 */
    void check() {
        faces.clear();
        claws.begin();
        root.visit(new PoseStack(), this);
        claws.inspect(frames);
        Collections.sort(faces);
        for (int index = 0; index < faces.size(); index = index + 1) {
            Face first = faces.get(index);
            for (int next = index + 1; next < faces.size(); next = next + 1) {
                Face second = faces.get(next);
                double gap = second.offset - first.offset;
                if (gap >= NEAR) {
                    break;
                }
                if (first.overlaps(second)) {
                    record(first, second, gap);
                }
            }
        }
        frames = frames + 1;
        total = total + faces.size();
    }

    /** 使用实际烘焙顶点，保留装配时避免共面而增加的厚度 */
    @Override
    public void visit(PoseStack.Pose pose, String path, int index, ModelPart.Cube cube) {
        ModelPart part = root;
        for (String child : path.split("/")) {
            if (!child.isEmpty()) {
                part = part.getChild(child);
            }
            if (!part.visible) {
                return;
            }
        }
        if (part.skipDraw) {
            return;
        }
        String label = path + "#" + index;
        int start = faces.size();
        for (ModelPart.Polygon polygon : cube.polygons) {
            faces.add(new Face(label, pose, polygon));
        }
        claws.add(label, faces, start);
    }

    /** 用稳定的零件名记录碰撞次数，区分精确重合和近距离平行面 */
    private void record(Face first, Face second, double gap) {
        String key = first.name + " " + second.name;
        if (first.name.compareTo(second.name) > 0) {
            key = second.name + " " + first.name;
        }
        Map<String, Integer> targets = close;
        if (gap < EPSILON) {
            targets = overlaps;
        }
        targets.put(key, targets.getOrDefault(key, 0) + 1);
    }

    /** 一次列出所有触发位置，便于按零件复查，不让下一轮修改重新引入共面 */
    void finish() {
        System.out.println("SURFACE poses=" + frames + " faces=" + total + " overlaps=" + overlaps.size()
                + " near=" + close.size());
        for (String pair : overlaps.keySet()) {
            System.out.println("SURFACE overlap " + pair + " count=" + overlaps.get(pair));
        }
        for (String pair : close.keySet()) {
            System.out.println("SURFACE near " + pair + " count=" + close.get(pair));
        }
        claws.finish();
        if (!overlaps.isEmpty() || !close.isEmpty() || total == 0) {
            throw new IllegalStateException("模型出现重合或过近的平行面，或未读取到模型表面");
        }
    }

    /** 用中心和相邻两条半边表示一个矩形，所有坐标已包含关节的旋转和平移 */
    static final class Face implements Comparable<Face> {
        final String name;
        final Vec3 center;
        final Vec3 horizontal;
        final Vec3 vertical;
        final Vec3 normal;
        final double offset;

        /** 从同一个顶点出发，取两条互相垂直的边 */
        Face(String label, PoseStack.Pose pose, ModelPart.Polygon polygon) {
            var vertices = polygon.vertices();
            Vec3 corner = point(pose, vertices[0]);
            horizontal = point(pose, vertices[1]).subtract(corner).scale(0.5);
            vertical = point(pose, vertices[3]).subtract(corner).scale(0.5);
            center = corner.add(horizontal).add(vertical);
            var direction = new Vector3f(polygon.normal());
            String axis = axis(direction);
            pose.pose().transformDirection(direction);
            normal = new Vec3(direction.x(), direction.y(), direction.z()).normalize();
            offset = center.dot(normal);
            name = label + axis;
        }

        /** 背对的两个面不会抢同一像素，平行面则要在双方的每条边上都有实际覆盖 */
        boolean overlaps(Face other) {
            if (normal.distanceToSqr(other.normal) > MAX_NORMAL_ERROR * MAX_NORMAL_ERROR) {
                return false;
            }
            Vec3 delta = center.subtract(other.center);
            return intersects(other, delta, horizontal) && intersects(other, delta, vertical)
                    && intersects(other, delta, other.horizontal) && intersects(other, delta, other.vertical);
        }

        /** 把两个面投影到给定方向，中心间距小于两个半径之和才有重叠 */
        private boolean intersects(Face other, Vec3 delta, Vec3 edge) {
            Vec3 axis = edge.normalize();
            double reach = radius(axis) + other.radius(axis);
            return Math.abs(delta.dot(axis)) < reach - EPSILON;
        }

        /** 两条半边沿该方向的投影长度相加，得到矩形的投影半径 */
        private double radius(Vec3 axis) {
            return Math.abs(horizontal.dot(axis)) + Math.abs(vertical.dot(axis));
        }

        /** 世界坐标乘回十六，得到与建模代码对应的尺寸 */
        private static Vec3 point(PoseStack.Pose pose, ModelPart.Vertex vertex) {
            var point = new Vector3f(vertex.worldX(), vertex.worldY(), vertex.worldZ());
            pose.pose().transformPosition(point);
            return new Vec3(point.x(), point.y(), point.z()).scale(ModelPart.Vertex.SCALE_FACTOR);
        }

        /** 输出面在零件上的原始朝向，用于找到对应的方体 */
        private static String axis(Vector3f direction) {
            if (direction.x() != 0) {
                if (direction.x() < 0) {
                    return "-X";
                }
                return "+X";
            }
            if (direction.y() != 0) {
                if (direction.y() < 0) {
                    return "-Y";
                }
                return "+Y";
            }
            if (direction.z() < 0) {
                return "-Z";
            }
            return "+Z";
        }

        /** 让可能处在同一平面上的面彼此相邻 */
        @Override
        public int compareTo(Face other) {
            return Double.compare(offset, other.offset);
        }
    }
}
