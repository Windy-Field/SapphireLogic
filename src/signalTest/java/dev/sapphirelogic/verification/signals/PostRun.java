package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.wire.PostRoute;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** 让两个编译码器隔着九根并排铺开的柱子传输单拍脉冲或完整的四位数 */
class PostRun extends Scenario {
    private static final int[] WEIGHTS = {8, 1, 2, 4};
    private final boolean single;

    /** 一组只使用位权 1，另一组用全部四个输入端 */
    PostRun(boolean single) {
        this("post_single_" + single, single, 70);
    }

    /** 断线测试沿用同一套布置，单独规定持续时间 */
    PostRun(String name, boolean single, int lastTick) {
        super(name, lastTick);
        this.single = single;
    }

    /** 两个接头向上接入底面，横向一段与地面粉线之间留出支撑层 */
    @Override
    void build(Circuit board) {
        BlockPos source = board.at(-4, 0);
        BlockPos target = board.at(4, 0);
        Direction front = board.front;
        Direction back = front.getOpposite();
        post(board, source.below(2), front, Direction.UP);
        post(board, target.below(2), back, Direction.UP);
        post(board, source.below(), Direction.UP, Direction.DOWN);
        post(board, target.below(), Direction.UP, Direction.DOWN);
        for (int step = -3; step <= 3; step = step + 1) {
            post(board, board.at(step, 0).below(2), back, front);
        }
        Direction start = front.getClockWise();
        board.put(source, board.device("sapphire_codec", start, true));
        board.put(target, board.device("sapphire_codec", front.getCounterClockWise(), false));
        if (single) {
            board.control("sapphire_lever", -5, 0);
            board.wire(5, 0);
            board.watch("input", -5, 0);
            board.watch("output", 5, 0);
        } else {
            Direction side = start;
            for (int weight : WEIGHTS) {
                BlockPos pin = source.relative(side);
                board.control("sapphire_lever", pin);
                board.watch("bit" + weight, pin);
                side = side.getClockWise();
            }
            board.watch("output", target);
        }
        board.watch("sent", source.below());
        board.watch("received", target.below());
    }

    /** 逐刻拨动真实拉杆，四位组包含每一种数值和连续的高低交替 */
    @Override
    void change(Circuit board, int tick) {
        if (single) {
            board.drive(-5, 0, PulseTrain.high(tick));
            return;
        }
        int value = InputLevel.value(tick);
        Direction side = board.front.getClockWise();
        for (int weight : WEIGHTS) {
            board.drive(board.at(-4, 0).relative(side), (value & weight) != 0);
            side = side.getClockWise();
        }
    }

    /** 只指定柱子的接头，传输数值由运行中的模组计算 */
    void post(Circuit board, BlockPos pos, Direction first, Direction second) {
        BlockState state = GameBridge.block("signal_post").defaultBlockState();
        board.put(pos, state.setValue(SignalPost.ROUTE, PostRoute.between(first, second)));
    }
}
