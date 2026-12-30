package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.converter.ConverterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 沿着成对的接头找两端的转换设备。每条线独立求值，贴在一起的铜壳不会互相供电 */
public final class PostLine {
    private final List<BlockPos> posts = new ArrayList<>();
    private int sources;
    private PostMode input = PostMode.BUS;
    private PostMode output = PostMode.BUS;
    private int value;

    /** 断开或转向时，原来两端的线路都要重新找信号源 */
    public static void changed(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        if (before.getBlock() instanceof SignalPost) {
            PostRoute old = before.getValue(SignalPost.ROUTE);
            // 写回读数不会改变接头，重新排队会让同一条线路反复计算
            if (after.is(before.getBlock()) && after.getValue(SignalPost.ROUTE) == old
                    && after.getValue(PostMode.MODE) == before.getValue(PostMode.MODE)
                    && after.getValue(PostMode.FIRST) == before.getValue(PostMode.FIRST)) {
                return;
            }
            WireNetwork.mark(level, pos.relative(old.first));
            WireNetwork.mark(level, pos.relative(old.second));
        }
        if (after.getBlock() instanceof SignalPost) {
            WireNetwork.mark(level, pos);
        }
        if (before.getBlock() instanceof ConverterBlock previous) {
            WireNetwork.mark(level, pos.relative(previous.redSide(before)));
        }
        if (after.getBlock() instanceof ConverterBlock next) {
            WireNetwork.mark(level, pos.relative(next.redSide(after)));
        }
    }

    /** 一轮更新中每根柱子只走一次，闭环也会在回到起点时停止 */
    static void update(ServerLevel level, BlockPos start, Set<BlockPos> visited, Map<BlockPos, BlockPos> receivers) {
        if (!visited.add(start)) {
            return;
        }
        PostLine line = new PostLine();
        line.posts.add(start);
        for (int index = 0; index < line.posts.size(); index = index + 1) {
            BlockPos pos = line.posts.get(index);
            PostRoute route = level.getBlockState(pos).getValue(SignalPost.ROUTE);
            line.follow(level, pos, route.first, visited, receivers);
            line.follow(level, pos, route.second, visited, receivers);
        }
        line.publish(level);
    }

    /** 只有相邻的两个接头正对才能接通。查询到区块边缘就停，不为找线路加载地图 */
    static boolean fits(Level level, BlockPos pos, Direction side) {
        BlockPos other = pos.relative(side);
        if (!SapphireSignal.loaded(level, other)) {
            return false;
        }
        BlockState state = level.getBlockState(other);
        Direction back = side.getOpposite();
        if (state.getBlock() instanceof SignalPost) {
            return state.getValue(SignalPost.ROUTE).has(back) && PostMode.at(state, back) == PostMode.BUS;
        }
        if (state.getBlock() instanceof ConverterBlock converter) {
            return converter.redSide(state) == back;
        }
        return false;
    }

    /** 遇到柱子继续走，遇到编码器读取数值，遇到译码器登记为接收端 */
    private void follow(ServerLevel level, BlockPos pos, Direction side, Set<BlockPos> visited,
                        Map<BlockPos, BlockPos> receivers) {
        PostMode mode = PostMode.at(level.getBlockState(pos), side);
        if (mode != PostMode.BUS) {
            terminal(level, pos, side, mode);
            return;
        }
        if (!fits(level, pos, side)) {
            return;
        }
        BlockPos next = pos.relative(side);
        BlockState state = level.getBlockState(next);
        if (state.getBlock() instanceof SignalPost) {
            if (visited.add(next)) {
                posts.add(next);
            }
            return;
        }
        ConverterBlock device = (ConverterBlock) state.getBlock();
        if (device.isSignalSource(state)) {
            sources = sources + 1;
            value = state.getValue(SignalPost.VALUE);
        } else {
            receivers.putIfAbsent(next, pos);
        }
    }

    /** 最外面的一格只读所选方向。蓝晶传一位，红石保留接触点的原始强度 */
    private void terminal(ServerLevel level, BlockPos pos, Direction side, PostMode mode) {
        if (!mode.input) {
            output = mode;
            return;
        }
        sources = sources + 1;
        input = mode;
        BlockPos neighbor = pos.relative(side);
        if (!SapphireSignal.loaded(level, neighbor)) {
            return;
        }
        if (mode == PostMode.BLUE_IN) {
            if (SapphireSignal.read(level, pos, side)) {
                value = 1;
            }
        } else {
            value = redstone(level, neighbor, side);
        }
    }

    /** 读红石粉时保留当前格的强度，不多扣一格。两个粉线接头不能绕过柱内的接口检查 */
    private int redstone(ServerLevel level, BlockPos pos, Direction side) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SignalPost) {
            return 0;
        }
        if (state.is(Blocks.REDSTONE_WIRE)) {
            return state.getValue(BlockStateProperties.POWER);
        }
        return level.getSignal(pos, side);
    }

    /** 两个输入相对或两端粉线异色时整段熄灭，防止用柱子绕过红蓝转换器 */
    private void publish(ServerLevel level) {
        if (sources != 1 || !output.accepts(input)) {
            value = 0;
        }
        for (BlockPos pos : posts) {
            BlockState state = level.getBlockState(pos);
            if (state.getValue(SignalPost.VALUE) != value) {
                BlockState next = state.setValue(SignalPost.VALUE, value);
                PostMode mode = state.getValue(PostMode.MODE);
                if (mode == PostMode.RED_OUT || mode == PostMode.BLUE_OUT) {
                    // 外端必须唤醒邻格的粉线，中间的柱子只更新读数和外观
                    level.setBlockAndUpdate(pos, next);
                } else {
                    level.setBlock(pos, next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }
}
