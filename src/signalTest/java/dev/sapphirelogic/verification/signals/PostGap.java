package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** 在同一条有电线路上尝试断开、错误转向和正确补回 */
final class PostGap extends PostRun {
    /** 保持输入到第三十刻，让断线和重新接通的结果各稳定几刻 */
    PostGap() {
        super("post_gap", true, 36);
    }

    /** 缺一根或接头朝向不对时都要断开，补回正确朝向的柱子才能恢复 */
    @Override
    void change(Circuit board, int tick) {
        BlockPos middle = board.center.below(2);
        if (tick == 1) {
            board.drive(-5, 0, true);
        }
        if (tick == 11) {
            board.put(middle, Blocks.AIR.defaultBlockState());
        }
        if (tick == 14) {
            post(board, middle, Direction.UP, Direction.DOWN);
        }
        if (tick == 18) {
            post(board, middle, board.front, board.front.getOpposite());
        }
        if (tick == 30) {
            board.drive(-5, 0, false);
        }
    }
}
