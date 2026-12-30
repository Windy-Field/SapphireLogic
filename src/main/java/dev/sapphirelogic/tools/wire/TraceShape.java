package dev.sapphirelogic.tools.wire;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 盖板上只有裸露的细线能使生物触电，透明的角落仍然可以安全踩过 */
final class TraceShape {
    // 脚底落在盖板顶面，只有紧贴板面的一小段高度会碰到上层粉线
    private static final int BOTTOM = WireCover.THICKNESS;
    private static final int TOP = BOTTOM + 1;
    private static final Map<WireRoute, List<AABB>> SHAPES = build();

    /** 每一种贴图朝向只计算一次接触范围 */
    private static Map<WireRoute, List<AABB>> build() {
        Map<WireRoute, List<AABB>> shapes = new EnumMap<>(WireRoute.class);
        for (WireRoute route : WireRoute.values()) {
            if (route == WireRoute.NORTH_SOUTH) {
                shapes.put(route, Block.box(6, BOTTOM, 0, 10, TOP, 16).toAabbs());
            } else if (route == WireRoute.EAST_WEST) {
                shapes.put(route, Block.box(0, BOTTOM, 6, 16, TOP, 10).toAabbs());
            } else {
                shapes.put(route, bend(route).toAabbs());
            }
        }
        return shapes;
    }

    /** 两个折点贴近细粉，避开玻璃中央露出的下层接头 */
    private static VoxelShape bend(WireRoute route) {
        VoxelShape shape = patch(route, 6, 0, 10, 4);
        shape = Shapes.or(shape, patch(route, 7, 4, 10, 5));
        shape = Shapes.or(shape, patch(route, 9, 5, 11, 6));
        shape = Shapes.or(shape, patch(route, 10, 6, 12, 7));
        shape = Shapes.or(shape, patch(route, 11, 7, 12, 9));
        return Shapes.or(shape, patch(route, 12, 6, 16, 10));
    }

    /** 先画东北角，再把坐标翻到实际朝向 */
    private static VoxelShape patch(WireRoute route, double left, double north, double right, double south) {
        if (route.includes(Direction.WEST)) {
            double oldLeft = left;
            left = 16 - right;
            right = 16 - oldLeft;
        }
        if (route.includes(Direction.SOUTH)) {
            double oldNorth = north;
            north = 16 - south;
            south = 16 - oldNorth;
        }
        return Block.box(left, BOTTOM, north, right, TOP, south);
    }

    /** 使用缓存的接触面，行走和寻路时都不需要反复拆分同一个形状 */
    static boolean touches(WireRoute route, AABB body) {
        for (AABB section : SHAPES.get(route)) {
            if (body.intersects(section)) {
                return true;
            }
        }
        return false;
    }
}
