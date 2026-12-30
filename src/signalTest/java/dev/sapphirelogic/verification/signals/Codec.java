package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 四位编译码器分别测试四路蓝晶转强度，以及一个底部强度转四路蓝晶 */
final class Codec extends Scenario {
    private static final int[] WEIGHTS = {8, 1, 2, 4};
    private final boolean encode;

    /** 轮流使用同一个摆放位置的两种工作模式 */
    Codec(boolean encode) {
        super("codec_encode_" + encode, 70);
        this.encode = encode;
    }

    /** 码位沿正面顺时针排列，原版压力板只在解码模式接到底面 */
    void build(Circuit board) {
        BlockState device = board.device("sapphire_codec", board.front, encode);
        if (!encode) {
            BlockPos input = board.center.below();
            board.support(input);
            board.put(input, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
            board.watch("source", input);
        }
        board.put(board.center, device);
        board.watch("power", board.center);
        Direction side = board.front;
        for (int weight : WEIGHTS) {
            BlockPos wire = board.center.relative(side);
            board.wire(wire);
            board.watch("bit" + weight, wire);
            if (encode) {
                board.control("sapphire_lever", board.center.relative(side, 2));
            }
            side = side.getClockWise();
        }
    }

    /** 两个方向使用同一份强度序列，方便验证每一位 */
    void change(Circuit board, int tick) {
        int value = InputLevel.value(tick);
        if (!encode) {
            InputLevel.set(board, board.center.below(), value);
            return;
        }
        Direction side = board.front;
        for (int weight : WEIGHTS) {
            boolean lit = (value & weight) != 0;
            board.drive(board.center.relative(side, 2), lit);
            side = side.getClockWise();
        }
    }
}
