package dev.sapphirelogic.tools.wire;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Set;

/** 上层的颜色只随材料和自身电平变化，下层继续使用普通蓝晶粉的颜色 */
public final class CrossingTint implements BlockTintSource {
    /** 渲染器每次读取本层实际强度 */
    @Override
    public int color(BlockState state) {
        return TraceColor.top(state);
    }

    /** 仅当上层材料或强度不同才需要另存一份颜色 */
    @Override
    public Set<Property<?>> relevantProperties() {
        return Set.of(CrossingBlock.TOP, CrossingBlock.POWER);
    }
}
