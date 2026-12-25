package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/** 在每个方块边界重新检查支撑，让同一根线可以在粉末和悬空线之间切换 */
final class CablePath {
    private static final int MAX_STEP = 1;
    private static final double EPSILON = 0.0001;
    final List<Part> parts = new ArrayList<>();
    final List<Vec3> bends = new ArrayList<>();
    private final Vec3 start;
    private final Vec3 end;
    private final Map<BlockPos, BlockState> supports = new HashMap<>();
    private Vec3 cursor;
    private String problem;

    /** 直角走线，长支路提前转弯，减少并排线之间的重叠 */
    CablePath(Level level, Vec3 start, Vec3 end) {
        this.start = start;
        this.end = end;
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
        if (problem == null) {
            climb(level, end.y, null);
        }
        if (problem == null) {
            checkReverse(level);
        }
    }

    /** 返回不能接线的原因。空值表示整条线路可以通行 */
    String problem() {
        return problem;
    }

    /** 服务端与客户端始终从信号源向接收端走同一条折线 */
    static String check(Level level, Cable cable) {
        CablePath path = route(level, cable);
        if (path == null) {
            return "unloaded";
        }
        return path.problem();
    }

    /** 剪线和接线检查使用同一条实际路径 */
    static CablePath route(Level level, Cable cable) {
        Socket output = cable.source.resolve(level);
        Socket input = cable.target.resolve(level);
        if (output == null || input == null) {
            return null;
        }
        Vec3 from = contact(level, cable.source.pos, output);
        Vec3 to = contact(level, cable.target.pos, input);
        return new CablePath(level, from, to);
    }

    /** 点击仍按拉杆选框判定，粉末只铺到金属底座，避免飘在手柄上 */
    static Vec3 contact(Level level, BlockPos pos, Socket socket) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LeverBlock) {
            Direction support = normal(state).getOpposite();
            return Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(support.getNormal()).scale(5.0 / 16));
        }
        return socket.anchor(pos);
    }

    /** 墙面和天花板上的端点也沿着实际安装面铺粉 */
    static Direction normal(BlockState state) {
        if (state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
            AttachFace face = state.getValue(BlockStateProperties.ATTACH_FACE);
            if (face == AttachFace.WALL) {
                return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            }
            if (face == AttachFace.CEILING) {
                return Direction.DOWN;
            }
        }
        return Direction.UP;
    }

    /** 只要沿途支撑或端点有变化，下一帧就按新地形画线 */
    boolean valid(Level level, Vec3 from, Vec3 to) {
        if (!start.equals(from) || !end.equals(to)) {
            return false;
        }
        for (Map.Entry<BlockPos, BlockState> entry : supports.entrySet()) {
            if (level.getBlockState(entry.getKey()) != entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    /** 客户端同时记录空气格，便于悬空线下方垫上方块时立即贴地 */
    private BlockState sampleState(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (level.isClientSide()) {
            supports.put(pos.immutable(), state);
        }
        return state;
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
        while (problem == null && Math.abs(current - destination) >= EPSILON) {
            Vec3 sample = cursor.add(Vec3.atLowerCornerOf(forward.getNormal()).scale(EPSILON));
            if (!SapphireSignal.loaded(level, BlockPos.containing(sample))) {
                problem = "unloaded";
                return;
            }
            double next = Math.min(destination, Math.floor(current) + 1);
            if (!positive) {
                next = Math.max(destination, Math.ceil(current) - 1);
            }
            // 先切到器件底座边缘，剩余半格再按地面或空气判断
            next = splitAtBase(level, axis, current, next, start);
            next = splitAtBase(level, axis, current, next, end);
            next = splitAtSupport(level, axis, current, next);
            Vec3 middle = cursor.with(axis, (current + next) / 2);
            double height = nextHeight(level, middle);
            if (problem != null) {
                return;
            }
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

    /** 从高处出发时，陡壁可能被画成悬空线。按原来的折点反向再检查一次 */
    private void checkReverse(Level level) {
        double height = end.y;
        for (int index = parts.size() - 1; index >= 0; index = index - 1) {
            Part part = parts.get(index);
            if (part.from.y != part.to.y) {
                continue;
            }
            Vec3 center = part.from.lerp(part.to, 0.5);
            Vec3 middle = center.with(Direction.Axis.Y, height);
            double next = nextHeight(level, middle);
            if (problem != null) {
                return;
            }
            if (!Double.isNaN(next)) {
                height = next;
            }
        }
    }

    /** 每次只允许爬一格，检查可到达的最高位置是否仍在墙内 */
    private double nextHeight(Level level, Vec3 middle) {
        double height = surface(level, middle);
        double checkY = middle.y;
        if (!Double.isNaN(height)) {
            checkY = Math.min(height, middle.y + MAX_STEP);
        }
        Vec3 probe = middle.with(Direction.Axis.Y, checkY + EPSILON);
        if (insideWall(level, probe)) {
            problem = "blocked";
        }
        return height;
    }

    /** 按粉末实际经过的位置检查碰撞箱，避免把空气、草和空心部分当成墙 */
    private boolean insideWall(Level level, Vec3 probe) {
        BlockPos pos = BlockPos.containing(probe);
        BlockState state = sampleState(level, pos);
        if (state.getBlock() instanceof SocketDevice) {
            // 端口可能嵌在底座内部，允许线进入两端的设备
            if (containsPin(pos, start) || containsPin(pos, end)) {
                return false;
            }
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        for (AABB box : shape.toAabbs()) {
            if (box.move(pos).contains(probe)) {
                return true;
            }
        }
        return false;
    }

    /** 方块顶面的端口属于脚下的那一格 */
    private boolean containsPin(BlockPos pos, Vec3 point) {
        return pos.equals(BlockPos.containing(point.x, point.y - EPSILON, point.z));
    }

    /** 拉杆、按钮和薄板只占方格的一部分，不能把整格都当成它的顶面 */
    private double splitAtBase(Level level, Direction.Axis axis, double current, double next, Vec3 pin) {
        BlockPos block = BlockPos.containing(pin.x, pin.y - EPSILON, pin.z);
        Vec3 sample = cursor.with(axis, (current + next) / 2);
        if (!sameColumn(block, sample)) {
            return next;
        }
        VoxelShape shape = sampleState(level, block).getShape(level, block);
        if (shape.isEmpty()) {
            return next;
        }
        AABB base = shape.bounds().move(block);
        return splitAtEdge(axis, current, next, base);
    }

    /** 楼梯和窄方块的高低变化可能在一格中间，走到实际边缘再升降 */
    private double splitAtSupport(Level level, Direction.Axis axis, double current, double next) {
        Vec3 sample = cursor.with(axis, (current + next) / 2);
        BlockPos cell = BlockPos.containing(sample.x, sample.y - EPSILON, sample.z);
        for (int offset = 1; offset >= -1; offset = offset - 1) {
            BlockPos pos = cell.above(offset);
            BlockState state = sampleState(level, pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            for (AABB box : shape.toAabbs()) {
                next = splitAtEdge(axis, current, next, box.move(pos));
            }
        }
        return next;
    }

    /** 选择走线方向上最近的边缘，支持从任意方向接线 */
    private double splitAtEdge(Direction.Axis axis, double current, double next, AABB base) {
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
                // 两个端口上下对齐时也要检查竖直路径，不能穿过中间的实心方块
                if (insideWall(level, middle)) {
                    problem = "blocked";
                    return;
                }
                face = wallAt(level, middle);
            }
            add(cursor.with(Direction.Axis.Y, next), face);
        }
    }

    /** 贴近竖直方块面时选用对应的外法线 */
    private Direction wallAt(Level level, Vec3 point) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Vec3 sample = point.add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.04));
            BlockPos pos = BlockPos.containing(sample);
            if (!SapphireSignal.loaded(level, pos)) {
                continue;
            }
            if (sampleState(level, pos).isFaceSturdy(level, pos, side.getOpposite())) {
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
                VoxelShape shape = sampleState(level, pos).getShape(level, pos);
                if (!Double.isNaN(surfaceTop(shape, pos, middle))) {
                    return pin.y;
                }
            }
        }
        for (int offset = 1; offset >= -1; offset = offset - 1) {
            BlockPos pos = cell.above(offset);
            BlockState state = sampleState(level, pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            double top = surfaceTop(shape, pos, middle);
            if (Math.abs(top - middle.y) <= MAX_STEP + EPSILON) {
                return top;
            }
        }
        return Double.NaN;
    }

    /** 只有两段贴地粉末相遇并且转弯时才补结点 */
    private void add(Vec3 next, Direction normal) {
        if (normal == Direction.UP && !parts.isEmpty()) {
            Part last = parts.get(parts.size() - 1);
            boolean previousX = last.from.x != last.to.x;
            boolean nextX = cursor.x != next.x;
            if (last.normal == Direction.UP && previousX != nextX) {
                bends.add(cursor);
            }
        }
        parts.add(new Part(cursor, next, normal));
        cursor = next;
    }

    /** 台阶的上下两半有不同高度，只取线段正下方的碰撞箱顶面 */
    private double surfaceTop(VoxelShape shape, BlockPos pos, Vec3 point) {
        double top = Double.NaN;
        for (AABB box : shape.toAabbs()) {
            AABB bounds = box.move(pos);
            if (point.x < bounds.minX || point.x >= bounds.maxX
                    || point.z < bounds.minZ || point.z >= bounds.maxZ) {
                continue;
            }
            if (Double.isNaN(top) || bounds.maxY > top) {
                top = bounds.maxY;
            }
        }
        return top;
    }

    /** 比较水平格坐标 */
    private boolean sameColumn(BlockPos cell, Vec3 point) {
        return cell.getX() == Math.floor(point.x) && cell.getZ() == Math.floor(point.z);
    }

    /** 法线表示贴在哪一面，空值表示这一段悬空 */
    static final class Part {
        final Vec3 from;
        final Vec3 to;
        final Direction normal;

        /** 缓存一格以内的直线段 */
        private Part(Vec3 from, Vec3 to, Direction normal) {
            this.from = from;
            this.to = to;
            this.normal = normal;
        }
    }
}
