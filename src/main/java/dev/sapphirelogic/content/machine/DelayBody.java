package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.content.block.SapphireDelayBlocks;
import dev.sapphirelogic.tools.signal.DelayLine;
import dev.sapphirelogic.tools.signal.SignalClock;
import dev.sapphirelogic.tools.signal.TimedDevice;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 各版本共用的单向延时板，只有输出变化时才通知下游线路 */
public abstract class DelayBody extends Block implements EntityBlock, WirePort, TimedDevice {
    public static final IntegerProperty DELAY = IntegerProperty.create("delay", DelayLine.MIN, DelayLine.MAX);
    private static final BooleanProperty HIGH = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 2.25, 15);
    static BlockEntityType<DelayEntity> type;

    /** 新放下的延时器关闭输出，等输入经过设定的时间才接通 */
    protected DelayBody(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        state = state.setValue(DELAY, DelayLine.MIN);
        registerDefaultState(state.setValue(HIGH, false));
    }

    /** 每块板都有自己的输入记录，方块与方块实体共用同一个注册名 */
    public static Block create(BlockBehaviour.Properties properties) {
        DelayBlock block = new DelayBlock(properties);
        Identifier id = Identifier.tryParse(SapphireLogic.MOD_ID + ":" + SapphireDelayBlocks.ID);
        type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, DelayEntity.createType(block));
        return block;
    }

    /** 方块实体只保存信号历史，不注册逐刻轮询器 */
    @Override
    public DelayEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DelayEntity(pos, state);
    }

    /** 档位变化不直接改输出，等下一个预约刻再从新位置读数 */
    protected Component adjust(Level level, BlockPos pos, BlockState state, Player player) {
        int previous = state.getValue(DELAY);
        int delay = DelayLine.adjust(previous, player.isShiftKeyDown());
        BlockEntity stored = level.getBlockEntity(pos);
        if (stored instanceof DelayEntity) {
            DelayEntity entity = (DelayEntity) stored;
            entity.line.resize(previous, delay, state.getValue(HIGH));
            entity.setChanged();
        }
        BlockState next = state.setValue(DELAY, delay);
        level.setBlock(pos, next, UPDATE_CLIENTS);
        SignalClock.request(level, pos, this);
        return status(next);
    }

    /** 操作提示和观察工具显示相同的实际档位 */
    public static Component status(BlockState state) {
        int delay = state.getValue(DELAY);
        if (delay == 1) {
            return Component.translatable("sapphirelogic.delay.single");
        }
        return Component.translatable("sapphirelogic.delay.ticks", delay);
    }

    /** 两条线路并排铺设时，左右侧面都不接线 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return face == front || face == front.getOpposite();
    }

    /** 只有正面蓝色触点可以供电 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING) == face && state.getValue(HIGH);
    }

    /** 和逻辑门一样，输出方向朝向玩家放置时的前方 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection());
    }

    /** 放在已通电的线路上也要采样，调档或改变输出时保留原有队列 */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this)) {
            SignalClock.request(level, pos, this);
        }
    }

    /** 用逻辑门的统一时钟处理输入，消除一排元件先后更新带来的差别 */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        SignalClock.due(level, pos, state, this);
    }

    /** 采样阶段只读取背面，临时状态里的电平还没有发送到前方 */
    @Override
    public BlockState sample(ServerLevel level, BlockPos pos, BlockState state) {
        Direction back = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        return state.setValue(HIGH, SapphireSignal.read(level, pos, back));
    }

    /** 每次预约向前推一个样本，短于档位的脉冲也会完整通过 */
    @Override
    public BlockState advance(ServerLevel level, BlockPos pos, BlockState previous, BlockState sampled) {
        BlockEntity stored = level.getBlockEntity(pos);
        if (!(stored instanceof DelayEntity)) {
            return previous;
        }
        DelayEntity entity = (DelayEntity) stored;
        int delay = previous.getValue(DELAY);
        int before = entity.line.saved();
        boolean output = entity.line.advance(sampled.getValue(HIGH), delay);
        if (before != entity.line.saved()) {
            entity.setChanged();
        }
        if (entity.line.hasPending(delay)) {
            SignalClock.request(level, pos, this);
        }
        return previous.setValue(HIGH, output);
    }

    /** 只把朝向、档位和实际输出同步给客户端 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, DELAY, HIGH);
    }

    /** 选框覆盖铜底板和顶部的输出触点 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** 底面需要和逻辑门一样的支撑 */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Blocks.REPEATER.defaultBlockState().canSurvive(level, pos);
    }

    /** 建筑旋转时保持输入输出的相对方向 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(front));
    }

    /** 镜像时档位和电平不变 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return rotate(state, mirror.getRotation(front));
    }
}
