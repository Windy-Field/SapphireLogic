package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 蓝晶粉与普通红石设备之间的开关规则，不改变蓝晶端口和转换器的方向 */
final class SwitchSignals {
    private static final int ON = 15;
    private static final TagKey<Block> ISOLATED = SapphireWireBlock.blockTag("isolated_wires");
    private static final TagKey<Block> DEVICES = SapphireWireBlock.blockTag("switch_devices");

    /** 方向从蓝晶粉指向相邻电源。只读设备自身的输出，避免把石块另一侧的红石粉读进来 */
    static boolean suppliesWire(ServerLevel level, BlockPos source, Direction direction) {
        BlockState state = level.getBlockState(source);
        if (state.getBlock() instanceof WirePort) {
            return SapphireSignal.emits(level, source, direction.getOpposite());
        }
        if (!external(state) || !state.isSignalSource()) {
            return false;
        }
        return state.getSignal(level, source, direction) > 0;
    }

    /** 原版从接收方指向信号源查询，沿反方向才能找到正在取电的方块 */
    static int output(BlockState wire, BlockGetter level, BlockPos pos, Direction direction) {
        if (!wire.getValue(SapphireWireBlock.POWERED)) {
            return 0;
        }
        BlockPos receiver = pos.relative(direction.getOpposite());
        if (level instanceof ServerLevel && !SapphireSignal.loaded((ServerLevel) level, receiver)) {
            return 0;
        }
        // 放置红石灯时目标格可能还是空气，不能要求设备已经存在
        if (external(level.getBlockState(receiver))) {
            return ON;
        }
        return 0;
    }

    /** 只给常见开关和设备绘制连接线，特殊机器可通过方块标签补充外观 */
    static boolean connects(BlockState neighbor, Direction face) {
        if (neighbor.getBlock() instanceof WirePort) {
            WirePort port = (WirePort) neighbor.getBlock();
            return port.connects(neighbor, face);
        }
        if (!external(neighbor)) {
            return false;
        }
        return neighbor.isSignalSource() || neighbor.is(DEVICES)
                || neighbor.hasProperty(BlockStateProperties.POWERED)
                || neighbor.hasProperty(BlockStateProperties.LIT)
                || neighbor.hasProperty(BlockStateProperties.ENABLED)
                || neighbor.hasProperty(BlockStateProperties.EXTENDED)
                || neighbor.hasProperty(BlockStateProperties.TRIGGERED);
    }

    /** 忽略空气和同一网络的粉线，普通机器即使没有可见的开关属性也能收到更新 */
    static boolean needsUpdate(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        return state.getBlock() instanceof WirePort || external(state);
    }

    /** 原版电源、线路和逻辑元件不跨色，整合包可用隔离标签补充其他模组的元件 */
    private static boolean external(BlockState state) {
        return !state.is(Blocks.LEVER)
                && !state.is(BlockTags.BUTTONS)
                && !state.is(Blocks.REDSTONE_WIRE)
                && !state.is(Blocks.REDSTONE_BLOCK)
                && !state.is(Blocks.REDSTONE_TORCH)
                && !state.is(Blocks.REDSTONE_WALL_TORCH)
                && !state.is(Blocks.REPEATER)
                && !state.is(Blocks.COMPARATOR)
                && !(state.getBlock() instanceof SapphireWireBlock)
                && !(state.getBlock() instanceof WirePort)
                && !state.is(ISOLATED);
    }
}
