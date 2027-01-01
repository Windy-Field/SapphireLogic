package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.StructurePattern;
import dev.sapphirelogic.resonance.tools.travel.SafeLanding;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 垂直对齐的完整站台从下往上编号。只有选择楼层或出发时才检查整根井道 */
public final class LiftRoute {
    public static final int CAPACITY = 16;
    private static final double OUTSIDE = 1.55;
    private static final double HALF_WIDTH = 0.9;
    private static final double ROOM_HEIGHT = 2.38;
    private static final double FOOT = 0.75;
    private static final StructurePattern FRAME = platform();

    /** 前缘机头两侧是石边框，四角接入铜块，中间九格玻璃下方托一块紫水晶 */
    private static StructurePattern platform() {
        StructurePattern pad = new StructurePattern();
        pad.key('C', "lift_corners");
        pad.key('S', "lift_frame");
        pad.key('G', "lift_glass");
        pad.key('A', "lift_core");
        pad.row(0, 0, "CS SC");
        pad.row(0, 1, "SGGGS");
        pad.row(0, 2, "SGGGS");
        pad.row(0, 3, "SGGGS");
        pad.row(0, 4, "CSSSC");
        pad.row(-1, 2, "A");
        return pad;
    }

    /** 先看机头是否仍在，防止乘坐期间拆台后仍把人送到半空 */
    public static boolean complete(ServerLevel level, BlockPos pos, Direction front) {
        if (!SapphireSignal.loaded(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(level.getBlockEntity(pos) instanceof LiftStation) || state.getValue(MachineBlock.FRONT) != front) {
            return false;
        }
        return FRAME.matches(level, pos, front);
    }

    /** 只查同一列、同方向的机头，横向相邻的升降台相互独立 */
    static List<BlockPos> floors(ServerLevel level, BlockPos base, Direction front) {
        List<BlockPos> floors = new ArrayList<>();
        var block = level.getBlockState(base).getBlock();
        for (int y = level.getMinY() + 1; y <= level.getMaxY() - 2; y = y + 1) {
            BlockPos pos = base.atY(y);
            if (level.getBlockState(pos).is(block) && complete(level, pos, front)) {
                floors.add(pos);
            }
        }
        return floors;
    }

    /** 轿厢在外侧垂直运行，无需穿过中间各层的实心楼板 */
    public static Vec3 berth(BlockPos station, Direction front) {
        Vec3 edge = Vec3.atBottomCenterOf(station);
        return edge.add(front.getStepX() * OUTSIDE, FOOT, front.getStepZ() * OUTSIDE);
    }

    /** 计算整个乘员空间的扫过范围，防止高速移动穿过一格障碍 */
    static AABB corridor(Vec3 from, Vec3 to) {
        double lower = Math.min(from.y, to.y);
        double upper = Math.max(from.y, to.y) + ROOM_HEIGHT;
        return new AABB(from.x - HALF_WIDTH, lower, from.z - HALF_WIDTH,
                from.x + HALF_WIDTH, upper, from.z + HALF_WIDTH);
    }

    /** 同一竖井只允许一辆车，即使两人同时从相隔较远的楼层呼叫 */
    public static boolean inUse(ServerLevel level, BlockPos station, Direction front) {
        Vec3 center = berth(station, front);
        AABB shaft = new AABB(center.x - HALF_WIDTH, level.getMinY(), center.z - HALF_WIDTH,
                center.x + HALF_WIDTH, level.getMaxY(), center.z + HALF_WIDTH);
        return !level.getEntitiesOfClass(LiftCar.class, shaft).isEmpty();
    }

    /** 检查流体、方块碰撞和世界边界，井道被挡时保留所有原有方块 */
    public static boolean clear(ServerLevel level, Vec3 from, Vec3 to) {
        AABB box = corridor(from, to);
        // 井道跨过区块交点时可能同时占四个区块，单查对角线会漏掉两个
        for (double x : new double[]{box.minX, box.maxX}) {
            for (double z : new double[]{box.minZ, box.maxZ}) {
                BlockPos bottom = BlockPos.containing(x, box.minY, z);
                BlockPos top = BlockPos.containing(x, box.maxY, z);
                if (!level.isInWorldBounds(bottom) || !level.isInWorldBounds(top)) {
                    return false;
                }
                if (!level.getWorldBorder().isWithinBounds(bottom) || !SapphireSignal.loaded(level, bottom)) {
                    return false;
                }
            }
        }
        if (level.containsAnyLiquid(box)) {
            return false;
        }
        return !level.getBlockCollisions(null, box).iterator().hasNext();
    }

    /** 乘客下到机头后的玻璃上，拒绝有火、积水或封头的落脚点 */
    public static BlockPos exit(ServerLevel level, BlockPos station, Direction front) {
        for (int back = 1; back <= 3; back = back + 1) {
            for (int right : new int[]{0, 1, -1}) {
                BlockPos pos = StructurePattern.at(station, front, right, 1, back);
                if (!SapphireSignal.loaded(level, pos)) {
                    continue;
                }
                if (!level.isInWorldBounds(pos.above()) || !level.getWorldBorder().isWithinBounds(pos)) {
                    continue;
                }
                var ground = level.getBlockState(pos.below());
                if (ground.isFaceSturdy(level, pos.below(), Direction.UP)
                        && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                        && SafeLanding.free(level, Vec3.atBottomCenterOf(pos))) {
                    return pos;
                }
            }
        }
        return null;
    }
}
