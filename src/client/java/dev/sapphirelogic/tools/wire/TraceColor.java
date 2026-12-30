package dev.sapphirelogic.tools.wire;

import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** 各个版本的世界和手册共用上层配色，红石强度越高，颜色越亮 */
public final class TraceColor {
    /** 两个蓝色端点沿用原粉线的冷色，红石层有十六档亮度 */
    public static int top(BlockState state) {
        int power = state.getValue(CrossingBlock.POWER);
        if (state.getValue(CrossingBlock.TOP) == CrossingBlock.Surface.REDSTONE) {
            return 0xFF000000 | RedstoneWireBlock.getColorForPower(power);
        }
        if (power > 0) {
            return SapphireDustAppearance.ON_COLOR;
        }
        return SapphireDustAppearance.OFF_COLOR;
    }
}
