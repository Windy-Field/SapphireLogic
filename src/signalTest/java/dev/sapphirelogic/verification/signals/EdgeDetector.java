package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;

/** 同一节点同时驱动直通输入和反相支路，检查与门是否在上升沿发出脉冲 */
class EdgeDetector extends Scenario {
    private final int side;
    private final int depth;
    private final boolean reverse;

    /** 左右镜像共用同一张布局，深度表示反相支路上串联的非门数 */
    EdgeDetector(int side, int depth) {
        this("edge_" + side + "_" + depth, side, depth, false, BlockPos.ZERO);
    }

    /** 同一块地面电路可以平移，也可以交换两条支路的安装次序 */
    EdgeDetector(String label, boolean reverse, int east, int up, int south) {
        this("layout_edge_" + label, 1, 1, reverse, new BlockPos(east, up, south));
    }

    /** 三次上升沿使用同一台电路，避免把换场地的误差算进时钟 */
    private EdgeDetector(String name, int side, int depth, boolean reverse, BlockPos shift) {
        super(name, 48, shift);
        this.side = side;
        this.depth = depth;
        this.reverse = reverse;
    }

    /** 中心粉线紧邻与门和首级非门，反相信号从后面绕回与门的另一侧 */
    void build(Circuit board) {
        board.control("sapphire_lever", 0, -side);
        board.wire(0, 0);
        if (!reverse) {
            board.gate("and", 0, side);
        }
        for (int step = 1; step <= depth; step = step + 1) {
            board.gate("not", -step, 0, board.front.getOpposite());
        }
        if (reverse) {
            board.gate("and", 0, side);
        }
        int back = -depth - 1;
        board.wire(back, 0);
        board.wire(back, side);
        for (int step = back; step <= 0; step = step + 1) {
            board.wire(step, side * 2);
        }
        board.wire(1, side);
        board.watch("source", 0, -side);
        board.watch("wire", 0, 0);
        board.watch("inverted", 0, side * 2);
        board.watch("gate", 0, side);
        board.watch("output", 1, side);
    }

    /** 同一电路重复三次，区分偶发丢失和稳定的方向差异 */
    void change(Circuit board, int tick) {
        int offset = tick % 16;
        board.drive(0, -side, offset >= 2 && offset < 10);
        if (offset == 2) {
            board.compare("and_inverter", tick, board.at(0, side), board.at(-1, 0));
        }
    }
}
