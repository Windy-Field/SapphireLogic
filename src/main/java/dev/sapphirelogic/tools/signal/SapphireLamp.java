package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.port.Socket;
import dev.sapphirelogic.tools.port.SocketDevice;
import java.util.List;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;

import java.util.function.ToIntFunction;

/** 六面都可接收蓝晶信号的灯，通电即亮，断电稍后熄灭 */
public final class SapphireLamp extends Block implements WirePort, SocketDevice {
    private static final int OFF_DELAY = 4;
    private static final int LIGHT = 15;
    private static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** 新放置的灯会在确定位置时重新检查周围电源 */
    private SapphireLamp(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    /** 灯只接收信号，不能给相邻的另一组线路供电 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return false;
    }

    /** 顶面中心是单比特接线口，四周保留普通交互空间 */
    @Override
    public List<Socket> sockets(BlockState state) {
        return List.of(Socket.bit("IN", true, state.getValue(LIT), null, Socket.top(Direction.NORTH, 8, 16, 8)));
    }

    /** 直接放在已有电源旁时也要亮起 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean powered = hasInput(context.getLevel(), context.getClickedPos());
        return defaultBlockState().setValue(LIT, powered);
    }

    /** 记录灯光状态，供光照计算和模型切换使用 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    /** 亮起不延迟，熄灭前等待四个游戏刻 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   Orientation orientation, boolean moved) {
        if (level.isClientSide()) {
            return;
        }
        boolean lit = state.getValue(LIT);
        boolean input = hasInput(level, pos);
        if (lit && !input) {
            level.scheduleTick(pos, this, OFF_DELAY);
        } else if (!lit && input) {
            level.setBlock(pos, state.setValue(LIT, true), UPDATE_CLIENTS);
        }
    }

    /** 延迟期间如果重新接通，就保持亮灯 */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && !hasInput(level, pos)) {
            level.setBlock(pos, state.setValue(LIT, false), UPDATE_CLIENTS);
        }
    }

    /** 任意一面有高电平即可点亮 */
    private boolean hasInput(Level level, BlockPos pos) {
        // 指示灯是共用的执行器，收到红石信号也会亮起
        if (level.hasNeighborSignal(pos)) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (SapphireSignal.read(level, pos, side)) {
                return true;
            }
        }
        return false;
    }

    /** 让灯的实际照明等级跟随状态变化 */
    public static final class Factory implements PlacedBlockFactory, ToIntFunction<BlockState> {
        /** 创建灯时登记动态亮度计算方法 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            properties.lightLevel(this);
            return new SapphireLamp(properties);
        }

        /** 发光时为十五级，熄灭时为零 */
        @Override
        public int applyAsInt(BlockState state) {
            if (state.getValue(LIT)) {
                return LIGHT;
            }
            return 0;
        }
    }
}
