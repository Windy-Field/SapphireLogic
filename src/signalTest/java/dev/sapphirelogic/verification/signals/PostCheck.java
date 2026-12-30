package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.wire.PostMode;
import dev.sapphirelogic.tools.wire.PostRoute;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 并排铺两条跨区块的接线柱，一条传蓝晶开关，一条保留红石强度 */
final class PostCheck {
    private static final int STEP = 4;
    private static final int VALUES = 16;
    private final Circuit board;
    private int age;

    /** 上一组交叉接线测试结束后才借用这层高度 */
    PostCheck(ServerLevel level) {
        board = new Circuit(level, new BlockPos(0, 119, 0), Direction.EAST);
    }

    /** 蓝晶输入每次翻转，红石输入从满强度减到零，其中一条停电时另一条仍要保持原值 */
    boolean finished() {
        if (age > STEP * VALUES) {
            return true;
        }
        if (age == 0) {
            line(0, PostMode.BLUE_IN, PostMode.BLUE_OUT);
            line(1, PostMode.RED_IN, PostMode.RED_OUT);
            board.control("sapphire_lever", -4, 0);
            board.wire(-3, 0);
            board.wire(3, 0);
            board.support(board.at(-4, 1));
            board.put(board.at(-4, 1), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
            redWire(-3);
            redWire(3);
        }
        if (age == STEP * VALUES) {
            board.clear();
            System.out.println("LAB POSTS OK analog=16 blue=16 parallel=2");
        } else {
            int word = age / STEP;
            boolean high = word % 2 == 1;
            int power = VALUES - 1 - word;
            if (age % STEP == 0) {
                board.drive(-4, 0, high);
                InputLevel.set(board, board.at(-4, 1), power);
            }
            if (age % STEP == STEP - 1) {
                check(high, power);
            }
        }
        age = age + 1;
        return false;
    }

    /** 只转换外面的两个接头，中间仍是普通四位接线柱 */
    private void line(int row, PostMode input, PostMode output) {
        BlockState post = GameBridge.block("signal_post").defaultBlockState();
        post = post.setValue(SignalPost.ROUTE, PostRoute.EAST_WEST);
        board.put(board.at(-2, row), PostMode.configure(post, input, Direction.WEST));
        board.put(board.at(2, row), PostMode.configure(post, output, Direction.EAST));
        for (int offset = -1; offset <= 1; offset = offset + 1) {
            board.put(board.at(offset, row), post);
        }
    }

    /** 两头各留一格红石粉，测到的是实际输入和输出的粉线强度 */
    private void redWire(int offset) {
        BlockPos pos = board.at(offset, 1);
        board.support(pos);
        board.put(pos, Blocks.REDSTONE_WIRE.defaultBlockState());
    }

    /** 同时读两端的实际方块，任何一端数值不同都要报告版本和位置 */
    private void check(boolean high, int power) {
        for (int offset : new int[]{-3, 3}) {
            var blue = board.level.getBlockState(board.at(offset, 0));
            var red = board.level.getBlockState(board.at(offset, 1));
            if (blue.getValue(SapphireWireBlock.POWERED) != high || red.getValue(BlockStateProperties.POWER) != power) {
                throw new IllegalStateException("接线柱端点 " + offset + " 预期 " + high + "/" + power
                        + "，实际 " + blue + "/" + red);
            }
        }
    }
}
