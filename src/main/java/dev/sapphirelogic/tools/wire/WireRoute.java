package dev.sapphirelogic.tools.wire;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 每层只占两个水平端口，另外两个端口留给另一层 */
public enum WireRoute implements StringRepresentable {
    NORTH_SOUTH("north_south", Direction.NORTH, Direction.SOUTH),
    EAST_WEST("east_west", Direction.EAST, Direction.WEST),
    NORTH_EAST("north_east", Direction.NORTH, Direction.EAST),
    SOUTH_EAST("south_east", Direction.SOUTH, Direction.EAST),
    SOUTH_WEST("south_west", Direction.SOUTH, Direction.WEST),
    NORTH_WEST("north_west", Direction.NORTH, Direction.WEST);

    private static final double CORNER = 0.23;
    private static final WireRoute[] ROUTES = values();
    private final String name;
    private final Direction first;
    private final Direction second;

    /** 两端不分输入输出，任一端有信号都能沿本层传到另一端 */
    WireRoute(String name, Direction first, Direction second) {
        this.name = name;
        this.first = first;
        this.second = second;
    }

    /** 两个现有接头优先保留下层走向，接头尚未铺齐时可以先做直通 */
    static WireRoute chooseLower(Player player, BlockHitResult hit, BlockState state) {
        if (state.getBlock() instanceof CrossingBlock) {
            return state.getValue(CrossingBlock.LOWER);
        }
        if (player.isShiftKeyDown()) {
            return pointedTop(player, hit).other();
        }
        List<Direction> ends = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var connection = RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(side);
            if (state.getValue(connection) != RedstoneSide.NONE) {
                ends.add(side);
            }
        }
        if (ends.size() == 2) {
            return WireRoute.between(ends.get(0), ends.get(1));
        }
        if (ends.size() == 1) {
            Direction end = ends.get(0);
            return WireRoute.between(end, end.getOpposite());
        }
        Direction facing = player.getDirection();
        return WireRoute.between(facing, facing.getOpposite()).other();
    }

    /** 接头已经有三四个时，潜行点角指定上层拐向，点边指定上层直线 */
    private static WireRoute pointedTop(Player player, BlockHitResult hit) {
        Vec3 point = hit.getLocation().subtract(Vec3.atCenterOf(hit.getBlockPos()));
        Direction horizontal = Direction.EAST;
        Direction vertical = Direction.SOUTH;
        if (point.x < 0) {
            horizontal = Direction.WEST;
        }
        if (point.z < 0) {
            vertical = Direction.NORTH;
        }
        boolean edgeX = Math.abs(point.x) >= CORNER;
        boolean edgeZ = Math.abs(point.z) >= CORNER;
        if (edgeX && edgeZ) {
            return WireRoute.between(horizontal, vertical);
        }
        Direction along = player.getDirection();
        if (edgeX) {
            along = horizontal;
        } else if (edgeZ) {
            along = vertical;
        }
        return WireRoute.between(along, along.getOpposite());
    }

    /** 两个端口确定唯一的直线或拐角 */
    public static WireRoute between(Direction first, Direction second) {
        if (first != second) {
            for (WireRoute route : ROUTES) {
                if (route.includes(first) && route.includes(second)) {
                    return route;
                }
            }
        }
        throw new IllegalArgumentException("接线需要两个不同的水平端口");
    }

    /** 以底下两个接头为准，分配上层直线或对角的弯线 */
    public WireRoute other() {
        if (this == NORTH_SOUTH) {
            return EAST_WEST;
        }
        if (this == EAST_WEST) {
            return NORTH_SOUTH;
        }
        return between(first.getOpposite(), second.getOpposite());
    }

    /** 只接收属于本层的方向，不提供上下端口 */
    public boolean includes(Direction side) {
        return side == first || side == second;
    }

    /** 随结构旋转两个端口 */
    WireRoute rotate(Rotation rotation) {
        return between(rotation.rotate(first), rotation.rotate(second));
    }

    /** 镜像时拐角换边，直线方向仍在原轴上 */
    WireRoute mirror(Mirror mirror) {
        return between(mirror.mirror(first), mirror.mirror(second));
    }

    /** 存档与方块模型使用同一组名字 */
    @Override
    public String getSerializedName() {
        return name;
    }
}
