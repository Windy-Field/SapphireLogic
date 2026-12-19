package dev.sapphirelogic.tools.wire;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** 可以和蓝晶线相接的方块，端口朝向以方块自己为参照 */
public interface WirePort {
    /** 该面是否有可连接的端子 */
    default boolean connects(BlockState state, Direction face) {
        return true;
    }

    /** 该面是否正在向外输出高电平 */
    boolean outputs(BlockState state, Direction face);
}
