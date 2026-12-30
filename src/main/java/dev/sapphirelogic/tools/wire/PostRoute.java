package dev.sapphirelogic.tools.wire;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 一根柱子只连两个面。六个面任选两个，共三种直通和十二种拐弯 */
public enum PostRoute implements StringRepresentable {
    NORTH_SOUTH(Direction.NORTH, Direction.SOUTH),
    EAST_WEST(Direction.EAST, Direction.WEST),
    UP_DOWN(Direction.UP, Direction.DOWN),
    NORTH_EAST(Direction.NORTH, Direction.EAST),
    NORTH_WEST(Direction.NORTH, Direction.WEST),
    SOUTH_EAST(Direction.SOUTH, Direction.EAST),
    SOUTH_WEST(Direction.SOUTH, Direction.WEST),
    NORTH_UP(Direction.NORTH, Direction.UP),
    SOUTH_UP(Direction.SOUTH, Direction.UP),
    EAST_UP(Direction.EAST, Direction.UP),
    WEST_UP(Direction.WEST, Direction.UP),
    NORTH_DOWN(Direction.NORTH, Direction.DOWN),
    SOUTH_DOWN(Direction.SOUTH, Direction.DOWN),
    EAST_DOWN(Direction.EAST, Direction.DOWN),
    WEST_DOWN(Direction.WEST, Direction.DOWN);

    private static final PostRoute[] ROUTES = values();
    public final Direction first;
    public final Direction second;
    public final VoxelShape shape;
    private final String name;

    /** 同一条路线的十六种电平共用选框，空手点侧面时可以准确选中柱身 */
    PostRoute(Direction first, Direction second) {
        this.first = first;
        this.second = second;
        name = first.getSerializedName() + "_" + second.getSerializedName();
        VoxelShape body = Block.box(3, 3, 3, 13, 13, 13);
        VoxelShape base = arm(Direction.DOWN);
        shape = Shapes.or(body, base, arm(first), arm(second));
    }

    /** 接头没有收发之分，调换两台编译码器的模式就能反向传输 */
    public boolean has(Direction face) {
        return first == face || second == face;
    }

    /** 从所选的两个面找到对应的路线，旋转和镜像也用这个方法 */
    public static PostRoute between(Direction start, Direction end) {
        if (start != end) {
            for (PostRoute route : ROUTES) {
                if (route.has(start) && route.has(end)) {
                    return route;
                }
            }
        }
        throw new IllegalArgumentException("接线柱必须连接不同的两个面");
    }

    /** 资源文件和存档使用同一组方向名称 */
    @Override
    public String getSerializedName() {
        return name;
    }

    /** 铜套从柱身伸到相邻方块的边界，转角内侧保留空隙 */
    private static VoxelShape arm(Direction side) {
        int east = side.getStepX() * 4;
        int up = side.getStepY() * 4;
        int south = side.getStepZ() * 4;
        return Block.box(4 + east, 4 + up, 4 + south, 12 + east, 12 + up, 12 + south);
    }
}
