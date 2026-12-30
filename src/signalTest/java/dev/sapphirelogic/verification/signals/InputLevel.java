package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 构造可控的原版红石输入，避免用十六种不同长度的红石线改变被测位置 */
final class InputLevel {
    /** 按游戏刻提供十六种强度，前半段逐级上升，后半段每刻翻转四位 */
    static int value(int tick) {
        if (tick < 48) {
            return tick / 3;
        }
        if (tick < 64 && tick % 2 == 1) {
            return 15;
        }
        return 0;
    }

    /** 严格只修改作为输入的测重压力板，不直接写转换器和粉线的输出 */
    static void set(Circuit board, BlockPos pos, int value) {
        BlockState plate = Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState();
        board.level.setBlockAndUpdate(pos, plate.setValue(BlockStateProperties.POWER, value));
    }
}
