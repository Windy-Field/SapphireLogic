package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 拉杆和按钮共用二值输出，开关状态由各自的原版交互维护 */
interface SwitchPort extends WirePort {
    /** 接通时向相邻的蓝晶元件输出 1 */
    @Override
    default boolean outputs(BlockState state, Direction face) {
        return state.getValue(BlockStateProperties.POWERED);
    }
}
