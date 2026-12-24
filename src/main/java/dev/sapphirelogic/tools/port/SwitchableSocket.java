package dev.sapphirelogic.tools.port;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/** 支持潜行右键切换接线材料的设备 */
public interface SwitchableSocket extends SocketDevice {
    /** 由设备重置原来的输出并告诉玩家新的接线方式 */
    void switchMaterial(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player);
}
