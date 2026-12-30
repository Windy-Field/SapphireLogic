package dev.sapphirelogic.verification.signals;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 单比特红蓝转换器的输入、内部强度和末端粉线分开观察 */
final class Bridge extends Scenario {
    private final boolean encode;

    /** 保持信号从后向前走，改变转换器的朝向和模式 */
    Bridge(boolean encode) {
        super("bridge_encode_" + encode, 70);
        this.encode = encode;
    }

    /** 编码时从蓝晶线输入，解码时输入原版压力板的红石强度 */
    void build(Circuit board) {
        Direction front = board.front;
        if (encode) {
            front = front.getOpposite();
        }
        board.support(board.center);
        board.put(board.center, board.device("signal_bridge", front, encode));
        if (encode) {
            board.control("sapphire_lever", -2, 0);
            board.wire(-1, 0);
            board.support(board.at(1, 0));
            board.put(board.at(1, 0), Blocks.REDSTONE_WIRE.defaultBlockState());
        } else {
            board.support(board.at(-1, 0));
            BlockState input = Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState();
            board.put(board.at(-1, 0), input);
            board.wire(1, 0);
        }
        board.watch("input", -1, 0);
        board.watch("power", 0, 0);
        board.watch("output", 1, 0);
    }

    /** 分开观察非零强度是否转为一和一是否转为十五 */
    void change(Circuit board, int tick) {
        if (encode) {
            board.drive(-2, 0, PulseTrain.high(tick));
        } else {
            InputLevel.set(board, board.at(-1, 0), InputLevel.value(tick));
        }
    }
}
