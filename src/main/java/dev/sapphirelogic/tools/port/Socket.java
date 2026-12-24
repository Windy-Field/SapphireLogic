package dev.sapphirelogic.tools.port;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 端口位置以方块左上角为基准，坐标单位与模型的十六像素网格一致 */
public final class Socket {
    public static final int BIT = 1;
    public static final int BUS = 4;
    private static final double RADIUS = 1.85 / 16;
    public final String name;
    public final boolean input;
    public final int width;
    public final int value;
    public final Direction side;
    public final Vec3 local;

    /** side 是对应的普通线路方向，空值表示整个设备共用一个接口 */
    public Socket(String name, boolean input, int width, int value, Direction side, Vec3 local) {
        this.name = name;
        this.input = input;
        this.width = width;
        this.value = value;
        this.side = side;
        this.local = local;
    }

    /** 没有指定方向的插口由整个设备共用 */
    boolean acceptsSide(Direction face) {
        return side == null || side == face;
    }

    /** 单比特插口遵循设备自己的信号状态 */
    public static Socket bit(String name, boolean input, boolean high, Direction side, Vec3 local) {
        int value = 0;
        if (high) {
            value = 1;
        }
        return new Socket(name, input, BIT, value, side, local);
    }

    /** 使用设备正面和右侧作为坐标轴，旋转时插口跟随模型 */
    public static Vec3 top(Direction front, double x, double y, double z) {
        Direction right = front.getClockWise();
        double east = (x - 8) * right.getStepX() + (8 - z) * front.getStepX();
        double south = (x - 8) * right.getStepZ() + (8 - z) * front.getStepZ();
        return new Vec3((8 + east) / 16, y / 16, (8 + south) / 16);
    }

    /** 得到插头在世界中的中心位置 */
    public Vec3 anchor(BlockPos pos) {
        return local.add(pos.getX(), pos.getY(), pos.getZ());
    }

    /** 两端共用同一套命中规则，只有落在插口上的点击才会截获 */
    public static Socket hit(BlockState state, BlockHitResult hit, boolean cutting) {
        if (!(state.getBlock() instanceof SocketDevice)) {
            return null;
        }
        SocketDevice device = (SocketDevice) state.getBlock();
        List<Socket> targets;
        if (cutting) {
            targets = device.existingSockets(state);
        } else {
            targets = device.sockets(state);
        }
        for (Socket socket : targets) {
            Vec3 center = socket.anchor(hit.getBlockPos());
            Vec3 offset = hit.getLocation().subtract(center);
            if (Math.abs(offset.x) <= RADIUS && Math.abs(offset.z) <= RADIUS && Math.abs(offset.y) <= RADIUS) {
                return socket;
            }
        }
        return null;
    }
}
