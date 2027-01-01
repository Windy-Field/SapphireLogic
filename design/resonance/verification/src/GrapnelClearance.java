package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.ListenerModel;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 把烘焙后的六个面还原成带方向的方盒，检查钩爪是否斜着穿进机身或另一根爪指 */
final class GrapnelClearance {
    private static final double TOLERANCE = 0.003;
    private final List<Solid> body = new ArrayList<>();
    private final List<Solid> moving = new ArrayList<>();
    private final List<Solid> obstacles = new ArrayList<>();
    private final Map<String, Double> worst = new TreeMap<>();
    private final Map<String, Integer> when = new TreeMap<>();
    private int tested;
    private double radius;
    private double top;
    private double bottom;

    /** 按实际方块尺寸放入玩家或台沿，坐标已经过模型朝向和缩放换算 */
    void obstacle(String name, Vec3 center, Vec3 half, double yaw) {
        obstacles.add(new Solid("scene/" + name, center, half, yaw));
    }

    /** 每帧只留下当前姿势的零件，累计保留最深的碰撞记录 */
    void begin() {
        body.clear();
        moving.clear();
        body.addAll(obstacles);
        obstacles.clear();
    }

    /** 只取六面完整的长方体，面坐标已经包含父关节转动和模型的材质间距 */
    void add(String label, List<ModelSurfaces.Face> faces, int start) {
        if (faces.size() - start != 6) {
            throw new IllegalStateException("零件缺少表面 " + label);
        }
        Solid part = new Solid(label, faces, start);
        // 用水平对角线的最远角覆盖任意朝向，再按脚底为零点换算高度
        double across = Math.abs(part.center.x) + part.width;
        double along = Math.abs(part.center.z) + part.depth;
        radius = Math.max(radius, Math.hypot(across, along));
        double height = 1.501 * 16 - part.center.y;
        top = Math.max(top, height + part.height);
        bottom = Math.min(bottom, height - part.height);
        if (part.side != 0) {
            moving.add(part);
        } else {
            body.add(part);
        }
    }

    /** 检查每个活动件与机身的相交情况，再检查两边钢缆和三根爪指之间的空隙 */
    void inspect(int frame) {
        for (int index = 0; index < moving.size(); index = index + 1) {
            Solid part = moving.get(index);
            for (Solid fixed : body) {
                compare(part, fixed, frame);
            }
            for (int other = 0; other < index; other = other + 1) {
                compare(part, moving.get(other), frame);
            }
        }
    }

    /** 先排除相距较远的方盒，只有可能相交的零件才需要精确计算 */
    private void compare(Solid first, Solid second, int frame) {
        if (first.separated(second) || first.fastened(second)) {
            return;
        }
        tested = tested + 1;
        double depth = first.penetration(second);
        if (depth <= TOLERANCE) {
            return;
        }
        String pair = first.name + " " + second.name;
        if (depth > worst.getOrDefault(pair, 0.0)) {
            worst.put(pair, depth);
            when.put(pair, frame);
        }
    }

    /** 发射前先验证整台机器的活动范围，后续飞出的钢缆单独扩展可见范围 */
    void checkBounds() {
        var limit = ListenerModel.visibleBounds(16);
        System.out.println("GRAPNEL bounds radius=" + radius + " top=" + top + " bottom=" + bottom);
        if (radius > limit.maxX || top > limit.maxY || bottom < limit.minY) {
            throw new IllegalStateException("有机身零件会被镜头边缘提前裁掉");
        }
    }

    /** 记录最大穿入深度和对应帧，便于回到运动过程复查关节角度 */
    void finish() {
        System.out.println("GRAPNEL clearance tests=" + tested + " intersections=" + worst.size());
        for (String pair : worst.keySet()) {
            System.out.println("GRAPNEL overlap " + pair + " depth=" + worst.get(pair) + " frame=" + when.get(pair));
        }
        if (tested == 0 || !worst.isEmpty()) {
            throw new IllegalStateException("钩爪实体间隙检查未通过");
        }
    }

    /** 每个盒子保存中心与三条互相垂直的半边，长度用模型像素表示 */
    private static final class Solid {
        private final String name;
        private final Vec3 center;
        private final Vec3[] half = new Vec3[3];
        private final double width;
        private final double height;
        private final double depth;
        private final int side;
        private final int finger;

        /** 身体正面不一定和站台平行，按实际朝向转动台沿和玩家碰撞箱 */
        Solid(String name, Vec3 center, Vec3 extent, double yaw) {
            this.name = name;
            this.center = center;
            side = 0;
            finger = -1;
            double sine = Math.sin(yaw);
            double cosine = Math.cos(yaw);
            half[0] = new Vec3(cosine, 0, sine).scale(extent.x);
            half[1] = new Vec3(0, extent.y, 0);
            half[2] = new Vec3(sine, 0, -cosine).scale(extent.z);
            width = Math.abs(half[0].x) + Math.abs(half[2].x);
            height = extent.y;
            depth = Math.abs(half[0].z) + Math.abs(half[2].z);
        }

        /** 每对相对表面的中心连线正好是一条边长，直接使用真实顶点得到尺寸 */
        Solid(String name, List<ModelSurfaces.Face> faces, int start) {
            this.name = name;
            side = sideOf(name);
            int socket = name.indexOf("/socket");
            int digit = -1;
            if (socket >= 0) {
                digit = Character.digit(name.charAt(socket + 7), 10);
            }
            finger = digit;
            Vec3 total = Vec3.ZERO;
            for (int index = start; index < faces.size(); index = index + 1) {
                total = total.add(faces.get(index).center);
            }
            center = total.scale(1.0 / 6);
            for (int index = start; index < faces.size(); index = index + 1) {
                ModelSurfaces.Face face = faces.get(index);
                if (face.name.endsWith("+X")) {
                    half[0] = face.center.subtract(center);
                } else if (face.name.endsWith("+Y")) {
                    half[1] = face.center.subtract(center);
                } else if (face.name.endsWith("+Z")) {
                    half[2] = face.center.subtract(center);
                }
            }
            width = Math.abs(half[0].x) + Math.abs(half[1].x) + Math.abs(half[2].x);
            height = Math.abs(half[0].y) + Math.abs(half[1].y) + Math.abs(half[2].y);
            depth = Math.abs(half[0].z) + Math.abs(half[1].z) + Math.abs(half[2].z);
        }

        /** 查询这个零件属于哪个腕座，零表示机身或腿部 */
        private int sideOf(String path) {
            if (path.startsWith("/body/claw-1") || path.startsWith("/body/beam-1")
                    || path.startsWith("/body/strut-1") || path.startsWith("/body/bracket-1")) {
                return -1;
            }
            if (path.startsWith("/body/claw1") || path.startsWith("/body/beam1")
                    || path.startsWith("/body/strut1") || path.startsWith("/body/bracket1")) {
                return 1;
            }
            return 0;
        }

        /** 任意一条世界坐标轴上有空隙就不会相交 */
        boolean separated(Solid other) {
            return Math.abs(center.x - other.center.x) >= width + other.width
                    || Math.abs(center.y - other.center.y) >= height + other.height
                    || Math.abs(center.z - other.center.z) >= depth + other.depth;
        }

        /** 同侧钢缆穿过导套，轴销穿过自己的关节，这些连接处本来就应当相接 */
        boolean fastened(Solid other) {
            if (other.name.startsWith("scene/")) {
                return false;
            }
            // 腕座固定在肩甲内侧，单独检查它是否挤进前腿和胸前的滑动甲片
            if (!name.contains("/guide/") && other.side == 0) {
                return !other.name.startsWith("/leg") && !other.name.startsWith("/body/plate")
                        && !other.name.startsWith("/body/receiver") && !other.name.startsWith("/body/core");
            }
            if (side != other.side) {
                return false;
            }
            if (finger < 0 && other.finger < 0) {
                if (name.contains("/line/") && (other.name.contains("strut") || other.name.contains("beam"))) {
                    return false;
                }
                if (other.name.contains("/line/") && (name.contains("strut") || name.contains("beam"))) {
                    return false;
                }
                // 发射座和爪头之间只有尾套能插入导槽，蓝晶销和前端铜座不能倒插回手腕
                if (freeHead() && !other.name.contains("/guide/")) {
                    return false;
                }
                return !other.freeHead() || name.contains("/guide/");
            }
            if (finger >= 0 && other.finger >= 0) {
                if (finger != other.finger) {
                    return false;
                }
                if (name.contains("/tooth") && !other.name.contains("/talon")) {
                    return false;
                }
                return !other.name.contains("/tooth") || name.contains("/talon");
            }
            String digit = name;
            if (finger < 0) {
                digit = other.name;
            }
            String base = other.name;
            if (finger < 0) {
                base = name;
            }
            if (!base.contains("/guide/")) {
                return false;
            }
            return !digit.contains("/talon");
        }

        /** 尾套和内部销轴有装配深度，外面的铜座和蓝晶销属于自由活动的爪头 */
        private boolean freeHead() {
            return name.contains("/rotor/pin") || name.contains("/rotor#2")
                    || name.contains("/rotor#3") || name.contains("/rotor#4");
        }

        /** 按分离轴定理，先看两个盒子的六条面法线，再看每对边的九条公垂线 */
        double penetration(Solid other) {
            Vec3 difference = other.center.subtract(center);
            double minimum = Double.MAX_VALUE;
            for (Vec3 axis : half) {
                minimum = Math.min(minimum, overlap(other, difference, axis));
                if (minimum <= TOLERANCE) {
                    return minimum;
                }
            }
            for (Vec3 axis : other.half) {
                minimum = Math.min(minimum, overlap(other, difference, axis));
            }
            if (minimum <= TOLERANCE) {
                return minimum;
            }
            for (Vec3 own : half) {
                for (Vec3 edge : other.half) {
                    Vec3 axis = own.cross(edge);
                    if (axis.lengthSqr() > 0.00000001) {
                        minimum = Math.min(minimum, overlap(other, difference, axis));
                    }
                }
            }
            return minimum;
        }

        /** 两个盒子在同一方向上各占半径之和，减去中心距离就是重叠长度 */
        private double overlap(Solid other, Vec3 difference, Vec3 direction) {
            Vec3 axis = direction.normalize();
            double reach = 0;
            for (int index = 0; index < half.length; index = index + 1) {
                reach = reach + Math.abs(half[index].dot(axis)) + Math.abs(other.half[index].dot(axis));
            }
            return reach - Math.abs(axis.dot(difference));
        }
    }
}
