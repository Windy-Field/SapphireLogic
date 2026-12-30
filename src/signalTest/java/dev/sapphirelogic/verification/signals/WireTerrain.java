package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** 用同一条折返长线测试平地、一格、连续两级和两格直墙 */
final class WireTerrain extends Scenario {
    private final int rise;
    private final boolean cliff;

    /** 每个场景只改变中段的高度 */
    WireTerrain(String label, int rise, boolean cliff) {
        super("terrain_" + label, 30);
        this.rise = rise;
        this.cliff = cliff;
    }

    /** 三段十三格长线加两次转弯，共四十五格，不需要中继设备 */
    void build(Circuit board) {
        board.control("sapphire_lever", -7, -4);
        for (int step = -6; step <= 6; step = step + 1) {
            board.wire(step, -4);
            board.wire(board.at(step, 4).above(rise));
        }
        for (int turn = 1; turn <= 3; turn = turn + 1) {
            board.wire(6, turn - 4);
            board.wire(board.at(-6, turn).above(rise));
        }
        for (int step = 6; step >= -6; step = step - 1) {
            int height = 0;
            if (step <= 0) {
                height = rise;
            }
            if (step == 0 && rise == 2 && !cliff) {
                height = 1;
            }
            BlockPos foot = board.at(step, 0);
            if (height == 2) {
                board.put(foot, Blocks.STONE.defaultBlockState());
            }
            board.wire(foot.above(height));
        }
        board.watch("source", -7, -4);
        board.watch("near", 1, 0);
        board.watch("far", board.at(-1, 0).above(rise));
        board.watch("output", board.at(6, 4).above(rise));
    }

    /** 一次只持续一刻，另一次持续八刻，中途断开再恢复一格 */
    void change(Circuit board, int tick) {
        boolean longPulse = tick >= 9 && tick < 17;
        board.drive(-7, -4, tick == 2 || longPulse);
        BlockPos gap = board.at(3, -4);
        if (tick == 11) {
            board.level.setBlockAndUpdate(gap, Blocks.AIR.defaultBlockState());
        }
        if (tick == 14) {
            board.level.setBlockAndUpdate(gap, GameBridge.block("sapphire_dust").defaultBlockState());
        }
    }
}
