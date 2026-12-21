package dev.sapphirelogic.tools.port;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** 在每个方块边界重新检查支撑，让同一根线可以在粉末和悬空线之间切换 */
final class CablePath {
    private static final int LIFETIME = 10;
    private static final double EPSILON = 0.0001;
    private final List<Part> parts = new ArrayList<>();
    private final List<Vec3> bends = new ArrayList<>();
    private final Vec3 start;
    private final Vec3 end;
    private final long created;
    private Vec3 cursor;

    /** 直角走线，长支路提前转弯，减少并排线之间的重叠 */
    CablePath(Level level, Vec3 start, Vec3 end) {
        this.start = start;
        this.end = end;
        created = level.getGameTime();
        cursor = start;
        double distanceX = Math.abs(start.x - end.x);
        double distanceZ = Math.abs(start.z - end.z);
        double fraction = 0.5;
        if (Math.min(distanceX, distanceZ) > 1.2) {
            fraction = 0.33;
        }
        if (distanceZ >= distanceX) {
            double turn = start.z + (end.z - start.z) * fraction;
            walk(level, Direction.Axis.Z, turn);
            walk(level, Direction.Axis.X, end.x);
            walk(level, Direction.Axis.Z, end.z);
        } else {
            double turn = start.x + (end.x - start.x) * fraction;
            walk(level, Direction.Axis.X, turn);
            walk(level, Direction.Axis.Z, end.z);
            walk(level, Direction.Axis.X, end.x);
        }
        climb(level, end.y, null);
    }

    /** 端口移动时立即重算，其他地形变化最多等待半秒 */
    boolean valid(Level level, Vec3 from, Vec3 to) {
        return start.equals(from) && end.equals(to) && level.getGameTime() - created < LIFETIME;
    }

    /** 接地段使用原版粉末贴图，只有没有支撑面的部分使用立体线 */
    void draw(CableMesh mesh, int width, int color) {
        for (int index = 0; index < parts.size(); index = index + 1) {
            Part part = parts.get(index);
            if (part.normal == null) {
                boolean first = index == 0 || parts.get(index - 1).normal != null;
                boolean last = index == parts.size() - 1 || parts.get(index + 1).normal != null;
                mesh.braid.draw(part.from, part.to, width, color, first, last);
            } else {
                mesh.dust.trace(part.from, part.to, part.normal, color, width);
            }
        }
        for (Vec3 point : bends) {
            mesh.dust.node(point, Direction.UP, color, 0.19);
        }
    }

    /** 分格取样，走到整格边界时不会把线的另一半画到空气中 */
    private void walk(Level level, Direction.Axis axis, double destination) {
        double current = cursor.get(axis);
        if (Math.abs(current - destination) < EPSILON) {
            return;
        }
        boolean positive = destination > current;
        Direction forward = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        if (!positive) {
            forward = forward.getOpposite();
        }
        while (Math.abs(current - destination) >= EPSILON) {
            double next = Math.min(destination, Math.floor(current) + 1);
            if (!positive) {
                next = Math.max(destination, Math.ceil(current) - 1);
            }
            // 先切到器件底座边缘，剩余半格再按地面或空气判断
            next = splitAtBase(level, axis, current, next, start);
            next = splitAtBase(level, axis, current, next, end);
            Vec3 middle = cursor.with(axis, (current + next) / 2);
            double height = surface(level, middle);
            Direction normal = null;
            if (!Double.isNaN(height)) {
                normal = Direction.UP;
                Direction wall = forward;
                if (height > cursor.y) {
                    wall = forward.getOpposite();
                }
                climb(level, height, wall);
            }
            add(cursor.with(axis, next), normal);
            current = next;
        }
    }

    /** 拉杆、按钮和薄板只占方格的一部分，不能把整格都当成它的顶面 */
    private double splitAtBase(Level level, Direction.Axis axis, double current, double next, Vec3 pin) {
        BlockPos block = BlockPos.containing(pin.x, pin.y - EPSILON, pin.z);
        Vec3 sample = cursor.with(axis, (current + next) / 2);
        if (!sameColumn(block, sample)) {
            return next;
        }
        VoxelShape shape = level.getBlockState(block).getShape(level, block);
        if (shape.isEmpty()) {
            return next;
        }
        AABB base = shape.bounds().move(block);
        for (double edge : new double[]{base.min(axis), base.max(axis)}) {
            if (current < edge - EPSILON && edge < next - EPSILON) {
                next = edge;
            }
            if (current > edge + EPSILON && edge > next + EPSILON) {
                next = edge;
            }
        }
        return next;
    }

    /** 楼梯侧面也贴粉，跨越没有侧壁的垂直空隙才画线缆 */
    private void climb(Level level, double height, Direction normal) {
        while (Math.abs(cursor.y - height) >= EPSILON) {
            double next = Math.min(height, Math.floor(cursor.y) + 1);
            if (height < cursor.y) {
                next = Math.max(height, Math.ceil(cursor.y) - 1);
            }
            Direction face = normal;
            if (face == null) {
                Vec3 middle = cursor.with(Direction.Axis.Y, (cursor.y + next) / 2);
                face = wallAt(level, middle);
            }
            add(cursor.with(Direction.Axis.Y, next), face);
        }
    }

    /** 贴近竖直方块面时选用对应的外法线 */
    private Direction wallAt(Level level, Vec3 point) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Vec3 sample = point.relative(side, 0.04);
            BlockPos pos = BlockPos.containing(sample);
            if (level.getBlockState(pos).isFaceSturdy(level, pos, side.getOpposite())) {
                return side.getOpposite();
            }
        }
        return null;
    }

    /** 粉末端点沿用实际设备高度，普通方块按碰撞顶面铺设 */
    private double surface(Level level, Vec3 middle) {
        BlockPos cell = BlockPos.containing(middle.x, middle.y - EPSILON, middle.z);
        for (Vec3 pin : new Vec3[]{start, end}) {
            if (sameColumn(cell, pin)) {
                BlockPos pos = BlockPos.containing(pin.x, pin.y - EPSILON, pin.z);
                VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
                if (!shape.isEmpty() && covers(shape, pos, middle)) {
                    return pin.y;
                }
            }
        }
        for (int offset = 1; offset >= -1; offset = offset - 1) {
            BlockPos pos = cell.above(offset);
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty() && covers(shape, pos, middle)) {
                double top = pos.getY() + shape.max(Direction.Axis.Y);
                if (Math.abs(top - middle.y) <= 1 + EPSILON) {
                    return top;
                }
            }
        }
        return Double.NaN;
    }

    /** 只有两段贴地粉末相遇并且转弯时才补结点 */
    private void add(Vec3 next, Direction normal) {
        if (normal == Direction.UP && !parts.isEmpty()) {
            Part last = parts.getLast();
            boolean previousX = last.from.x != last.to.x;
            boolean nextX = cursor.x != next.x;
            if (last.normal == Direction.UP && previousX != nextX) {
                bends.add(cursor);
            }
        }
        parts.add(new Part(cursor, next, normal));
        cursor = next;
    }

    /** 只使用采样点正下方的表面 */
    private boolean covers(VoxelShape shape, BlockPos pos, Vec3 point) {
        AABB bounds = shape.bounds().move(pos);
        return point.x >= bounds.minX && point.x <= bounds.maxX
                && point.z >= bounds.minZ && point.z <= bounds.maxZ;
    }

    /** 比较水平格坐标 */
    private boolean sameColumn(BlockPos cell, Vec3 point) {
        return cell.getX() == Math.floor(point.x) && cell.getZ() == Math.floor(point.z);
    }

    /** 法线表示贴在哪一面，空值表示这一段悬空 */
    private static final class Part {
        private final Vec3 from;
        private final Vec3 to;
        private final Direction normal;

        /** 缓存一格以内的直线段 */
        private Part(Vec3 from, Vec3 to, Direction normal) {
            this.from = from;
            this.to = to;
            this.normal = normal;
        }
    }
}
