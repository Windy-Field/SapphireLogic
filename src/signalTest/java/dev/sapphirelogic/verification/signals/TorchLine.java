package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 蓝晶火把检查支撑面供电和两刻延迟，低频施加脉冲以避开原版烧毁条件 */
final class TorchLine extends Scenario {
    private final boolean wall;

    /** 比较立在地上的火把和安装在侧墙上的火把 */
    TorchLine(boolean wall) {
        super("torch_wall_" + wall, 58);
        this.wall = wall;
    }

    /** 输入粉线抵达支撑块，火把另一侧接蓝晶粉 */
    void build(Circuit board) {
        board.control("sapphire_lever", -3, 0);
        board.wire(-2, 0);
        board.wire(-1, 0);
        board.put(board.center, Blocks.STONE.defaultBlockState());
        Direction normal = Direction.UP;
        if (wall) {
            normal = board.front;
        }
        BlockPos torch = board.center.relative(normal);
        BlockState body = GameBridge.block("sapphire_torch").defaultBlockState();
        board.put(torch, body.setValue(BlockStateProperties.FACING, normal));
        BlockPos end = torch.relative(board.front);
        board.wire(end);
        board.watch("wire", -1, 0);
        board.watch("torch", torch);
        board.watch("output", end);
    }

    /** 分别维持一、二、三和十刻 */
    void change(Circuit board, int tick) {
        boolean high = tick == 2;
        if (tick >= 12 && tick < 14) {
            high = true;
        }
        if (tick >= 22 && tick < 25) {
            high = true;
        }
        if (tick >= 34 && tick < 44) {
            high = true;
        }
        board.drive(-3, 0, high);
    }
}
