package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 一根线、两级非门和独立灯。既能观察短高脉冲，也能观察非门形成的短低脉冲 */
final class PulseLine extends Scenario {
    /** 三种观测点共用同一串输入 */
    PulseLine() {
        super("line", PulseTrain.LAST);
    }

    /** 先装开关和两级门，灯接在线的侧面，计算时不以灯代替输出 */
    void build(Circuit board) {
        board.control("sapphire_lever", -6, 0);
        for (int step = -5; step <= 0; step = step + 1) {
            board.wire(step, 0);
        }
        board.gate("not", 1, 0);
        board.wire(2, 0);
        board.gate("not", 3, 0);
        board.wire(4, 0);
        board.put(board.at(0, 1), GameBridge.block("sapphire_lamp").defaultBlockState());
        board.watch("source", -6, 0);
        board.watch("wire", 0, 0);
        board.watch("first", 1, 0);
        board.watch("second", 3, 0);
        board.watch("output", 4, 0);
        board.watch("light", 0, 1);
    }

    /** 末尾同一刻先开再关，在两次拨动之间专门读一次原始粉线 */
    void change(Circuit board, int tick) {
        if (tick == 151) {
            board.drive(-6, 0, true);
            BlockPos wire = board.at(0, 0);
            if (!board.level.getBlockState(wire).getValue(BlockStateProperties.POWERED)) {
                throw new IllegalStateException("短暂电平未传到末端 " + wire);
            }
        }
        board.drive(-6, 0, PulseTrain.high(tick));
    }
}
