package dev.sapphirelogic.tools.wire;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Set;

/** 告诉客户端如何给蓝晶粉着色，以及什么时候需要重新读取颜色 */
public final class SapphireDustTint implements BlockTintSource {
    /** 根据开关选择颜色，原版红石粉继续使用自己的配色 */
    @Override
    public int color(BlockState state) {
        if (state.getValue(SapphireWireBlock.POWERED)) {
            return SapphireDustAppearance.ON_COLOR;
        }
        return SapphireDustAppearance.OFF_COLOR;
    }

    /** 即使线路形状完全一样，开和关也要分别缓存颜色 */
    @Override
    public Set<Property<?>> relevantProperties() {
        return Set.of(SapphireWireBlock.POWERED);
    }
}
