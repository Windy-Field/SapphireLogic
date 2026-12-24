package dev.sapphirelogic.tools.port;

import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

/** 设备按自己的朝向和工作模式给出可点击的插口 */
public interface SocketDevice {
    /** 返回当前状态下的端口位置、方向和可输出的数值 */
    List<Socket> sockets(BlockState state);

    /** 有独立面板的器件可以显示插口提示，普通建筑方块可关闭 */
    default boolean showSocketHint() {
        return true;
    }

    /** 默认所有插口都能新接和拆除，设备可以额外保留已经接好的旧线 */
    default List<Socket> existingSockets(BlockState state) {
        return sockets(state);
    }

    /** 读取固定端口编号，方块旋转后接线仍跟随原来的编号 */
    static Socket find(BlockState state, String name) {
        if (state.getBlock() instanceof SocketDevice) {
            SocketDevice device = (SocketDevice) state.getBlock();
            for (Socket socket : device.existingSockets(state)) {
                if (socket.name.equals(name)) {
                    return socket;
                }
            }
        }
        return null;
    }
}
