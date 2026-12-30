package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.wire.WireNetwork;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 六版共用的方波时钟，靠预约刻翻转信号，关机时没有轮询 */
public abstract class CrystalClock extends Block implements WirePort {
    private static final int[] PERIODS = {2, 4, 8, 10, 20, 40, 80, 160};
    private static final int DEFAULT_INDEX = 4;
    private static final BooleanProperty RUNNING = BooleanProperty.create("running");
    private static final BooleanProperty HIGH = BlockStateProperties.POWERED;
    private static final IntegerProperty RATE = IntegerProperty.create("rate", 0, PERIODS.length - 1);
    private static final VoxelShape BODY = Block.box(0, 0, 0, 16, 10, 16);

    /** 初始关闭，默认一秒一个完整周期 */
    protected CrystalClock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        state = state.setValue(RUNNING, false).setValue(HIGH, false);
        registerDefaultState(state.setValue(RATE, DEFAULT_INDEX));
    }

    /** 普通右键切换周期。潜行右键启停，旧的预约结束后才开始下一次完整脉冲 */
    protected Component adjust(Level level, BlockPos pos, BlockState state, Player player) {
        BlockState next;
        if (player.isShiftKeyDown()) {
            next = setRunning(level, pos, state, !isRunning(state));
        } else {
            int index = (state.getValue(RATE) + 1) % PERIODS.length;
            next = state.setValue(RATE, index);
            level.setBlock(pos, next, UPDATE_CLIENTS);
        }
        return status(next);
    }

    /** 手册读取实际档位数量，增减档位时和机器一起更新 */
    public static int rateCount() {
        return PERIODS.length;
    }

    /** 返回指定档位的完整周期，不把可修改的数组交给外部 */
    public static int period(int index) {
        return PERIODS[index];
    }

    /** 只在方块状态副本里演示转动，不向世界登记预约刻 */
    public static BlockState preview(BlockState state, int index, boolean powered) {
        BlockState active = state.setValue(RUNNING, true).setValue(RATE, index);
        return active.setValue(HIGH, powered);
    }

    /** 返回当前启停状态、完整周期和频率，不触发调档 */
    public Component status(BlockState state) {
        String key = "sapphirelogic.clock.off";
        if (state.getValue(RUNNING)) {
            key = "sapphirelogic.clock.on";
        }
        int period = PERIODS[state.getValue(RATE)];
        return Component.translatable(key, period, 20.0 / period);
    }

    /** 供电路装置检查振荡器是否已经由玩家启动 */
    public boolean isRunning(BlockState state) {
        return state.getValue(RUNNING);
    }

    /** 手动开关和祭坛共用一个启动过程，不改变档位和已有预约刻 */
    public BlockState setRunning(Level level, BlockPos pos, BlockState state, boolean start) {
        if (start == isRunning(state)) {
            return state;
        }
        BlockState next = state.setValue(RUNNING, start).setValue(HIGH, false);
        apply(level, pos, next);
        if (start) {
            level.scheduleTick(pos, this, 1);
        }
        return next;
    }

    /** 高电平和低电平各占半个周期，改档后不会提前截断正在输出的半拍 */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RUNNING)) {
            return;
        }
        apply(level, pos, state.cycle(HIGH));
        int duration = PERIODS[state.getValue(RATE)] / 2;
        level.scheduleTick(pos, this, duration);
    }

    /** 蓝色触点指向放置时玩家面朝的方向 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection());
    }

    /** 侧面不搭线，防止相邻时钟互相干扰 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING) == face;
    }

    /** 只给蓝晶网络提供信号 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return connects(state, face) && state.getValue(HIGH);
    }

    /** 方向、档位、启停和电平全部随方块保存 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, RATE, RUNNING, HIGH);
    }

    /** 拾取范围包含晶体和两枚支架 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BODY;
    }

    /** 结构旋转时输出端跟随电路转动 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(front));
    }

    /** 镜像时交换对应的水平方向 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    /** 先改变实际电平，再通知相邻蓝晶粉和门电路 */
    private void apply(Level level, BlockPos pos, BlockState next) {
        level.setBlock(pos, next, UPDATE_ALL);
        WireNetwork.updateAround(level, pos);
    }
}
