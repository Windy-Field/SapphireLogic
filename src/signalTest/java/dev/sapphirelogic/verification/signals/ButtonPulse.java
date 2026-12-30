package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 实际按钮和人工预约释放分成两种实验，后者只交换同刻任务的先后次序 */
final class ButtonPulse extends Scenario {
    private final boolean releaseFirst;
    private static final int PRESS = 2;
    private static final int GAP = 10;
    private static final int WIDTHS = 4;
    private static final int NORMAL = 44;

    /** 同样高电平宽度，分别在通知门之前和之后预约松开 */
    ButtonPulse(boolean releaseFirst) {
        super(label(releaseFirst), 72);
        this.releaseFirst = releaseFirst;
    }

    /** 用调度顺序区分两组，便于直接配对比较 */
    private static String label(boolean early) {
        if (early) {
            return "release_first";
        }
        return "sample_first";
    }

    /** 第一只门反相，第二只门还原，入口和出口都留有粉线测点 */
    void build(Circuit board) {
        board.control("sapphire_button", -2, 0);
        board.wire(-1, 0);
        board.gate("not", 0, 0);
        board.wire(1, 0);
        board.gate("not", 2, 0);
        board.wire(3, 0);
        board.watch("source", -2, 0);
        board.watch("wire", -1, 0);
        board.watch("first", 0, 0);
        board.watch("second", 2, 0);
        board.watch("output", 3, 0);
    }

    /** 通过游戏的预约刻队列释放按钮，最后调用一次原有按压方法作为对照 */
    void change(Circuit board, int tick) {
        BlockPos button = board.at(-2, 0);
        if (tick == NORMAL) {
            GameBridge.press(board.level, button);
            return;
        }
        int elapsed = tick - PRESS;
        if (elapsed < 0 || elapsed % GAP != 0 || elapsed >= GAP * WIDTHS) {
            return;
        }
        int width = 1 + elapsed / GAP;
        BlockState idle = board.level.getBlockState(button);
        Block type = idle.getBlock();
        if (releaseFirst) {
            board.level.scheduleTick(button, type, width);
        }
        board.level.setBlockAndUpdate(button, idle.setValue(BlockStateProperties.POWERED, true));
        if (!releaseFirst) {
            board.level.scheduleTick(button, type, width);
        }
        board.compare("release_gate", tick, button, board.at(0, 0));
    }
}
