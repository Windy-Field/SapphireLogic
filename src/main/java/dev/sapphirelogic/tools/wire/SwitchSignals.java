package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.compat.ProtectedNames;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 蓝晶粉与普通设备之间的开关规则，不改变蓝晶端口和转换器的方向 */
final class SwitchSignals {
    private static final int ON = 15;
    private static final Map<Block, Boolean> REDSTONE_DEVICES = new ConcurrentHashMap<>();
    private static final TagKey<Block> ISOLATED = WirePlatform.blockTag("isolated_wires");
    private static final TagKey<Block> DEVICES = WirePlatform.blockTag("switch_devices");

    /** 方向从蓝晶粉指向相邻电源。只读设备自身的输出，避免把石块另一侧的红石粉读进来 */
    static boolean suppliesWire(ServerLevel level, BlockPos source, Direction direction) {
        BlockState state = level.getBlockState(source);
        if (state.getBlock() instanceof CrossingBlock) {
            // 交叉点是导线的一部分，读旧电平会使整根线在断电后自锁
            return false;
        }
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
        if (wire.getBlock() instanceof CrossingBlock) {
            if (!CrossingBlock.bluePower(wire, direction.getOpposite())) {
                return 0;
            }
        } else if (!wire.getValue(SapphireWireBlock.POWERED)) {
            return 0;
        }
        BlockPos receiver = pos.relative(direction.getOpposite());
        if (level instanceof ServerLevel && !SapphireSignal.loaded((ServerLevel) level, receiver)) {
            return 0;
        }
        // 放置前原版先向空位查询电平，预先供电会让刚放下的红石灯误亮
        BlockState target = level.getBlockState(receiver);
        if (!target.canBeReplaced() && external(target)) {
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

    /** 放置前读到的是空位，放好后普通门和开关设备还需要按实际位置读取电平 */
    static boolean needsInput(BlockState state) {
        if (state.getBlock() instanceof SapphireWireBlock || state.getBlock() instanceof WirePort) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.POWERED) && !state.getValue(BlockStateProperties.POWERED)) {
            return true;
        }
        return state.is(DEVICES);
    }

    /** 只在确有通电的蓝晶粉贴着设备时发出补充通知 */
    static BlockPos activeWire(ServerLevel level, BlockPos receiver) {
        for (Direction side : Direction.values()) {
            BlockPos source = receiver.relative(side);
            if (!SapphireSignal.loaded(level, source)) {
                continue;
            }
            BlockState wire = level.getBlockState(source);
            boolean dust = wire.getBlock() instanceof SapphireWireBlock || wire.getBlock() instanceof CrossingBlock;
            if (dust && output(wire, level, source, side) > 0) {
                return source;
            }
        }
        return null;
    }

    /** 取电、供电、连接外观和邻居通知共用同一条隔离规则 */
    private static boolean external(BlockState state) {
        if (state.isAir() || state.is(Blocks.LEVER) || state.is(BlockTags.BUTTONS) || state.is(ISOLATED)) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof SapphireWireBlock || block instanceof WirePort) {
            return false;
        }
        return !redstoneDevice(state);
    }

    /** 同一种方块只查一次名称，粉线更新时直接复用结果 */
    static boolean redstoneDevice(BlockState state) {
        Block block = state.getBlock();
        return REDSTONE_DEVICES.computeIfAbsent(block, SwitchSignals::requiresRedstone);
    }

    /** 有些设备的方块名和物品名不同，两者只要有一个是红石专用名称就隔离 */
    private static boolean requiresRedstone(Block block) {
        String id = BuiltInRegistries.BLOCK.getKey(block).toString();
        if (ProtectedNames.redstone(id, block.getDescriptionId())) {
            return true;
        }
        Item item = block.asItem();
        if (item == Items.AIR) {
            return false;
        }
        String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
        return ProtectedNames.redstone(itemId, item.getDescriptionId());
    }
}
