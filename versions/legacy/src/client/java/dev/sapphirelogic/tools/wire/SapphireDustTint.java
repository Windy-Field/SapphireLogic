package dev.sapphirelogic.tools.wire;

import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** 旧版使用方块染色回调，触点和铺地粉末共用同一配色 */
public final class SapphireDustTint implements BlockColor {
    private final boolean contact;

    /** 逻辑门使用固定触点颜色，粉线随信号变化 */
    public SapphireDustTint(boolean contact) {
        this.contact = contact;
    }

    /** 根据方块通电状态返回颜色 */
    @Override
    public int getColor(BlockState state, BlockAndTintGetter level, BlockPos pos, int layer) {
        if (state.getBlock() instanceof CrossingBlock && layer == 1) {
            return TraceColor.top(state);
        }
        if (contact) {
            return 0xFF548CF0;
        }
        if (state.getValue(SapphireWireBlock.POWERED)) {
            return SapphireDustAppearance.ON_COLOR;
        }
        return SapphireDustAppearance.OFF_COLOR;
    }
}
