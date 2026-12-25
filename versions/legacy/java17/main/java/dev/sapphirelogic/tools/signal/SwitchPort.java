package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.port.Socket;
import dev.sapphirelogic.tools.port.SocketDevice;
import java.util.List;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 拉杆和按钮共用二值输出，开关状态由各自的原版交互维护 */
interface SwitchPort extends WirePort, SocketDevice {
    /** 拉杆和按钮的插头位于玩家可以点到的外表面中央 */
    @Override
    default List<Socket> sockets(BlockState state) {
        Direction normal = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        AttachFace face = state.getValue(BlockStateProperties.ATTACH_FACE);
        if (face == AttachFace.FLOOR) {
            normal = Direction.UP;
        } else if (face == AttachFace.CEILING) {
            normal = Direction.DOWN;
        }
        AABB shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
        Vec3 center = shape.getCenter();
        Direction.Axis axis = normal.getAxis();
        double half = (shape.max(axis) - shape.min(axis)) / 2;
        Vec3 tip = center.add(Vec3.atLowerCornerOf(normal.getNormal()).scale(half));
        return List.of(Socket.bit("Y", false, state.getValue(BlockStateProperties.POWERED), null, tip));
    }

    /** 接通时向相邻的蓝晶元件输出 1 */
    @Override
    default boolean outputs(BlockState state, Direction face) {
        return state.getValue(BlockStateProperties.POWERED);
    }
}
