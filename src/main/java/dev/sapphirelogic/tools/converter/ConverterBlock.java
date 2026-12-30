package dev.sapphirelogic.tools.converter;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.signal.SignalClock;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** 双向接口共用的放置、模式切换和信号更新。编码时蓝晶输入，译码时红石输入 */
public abstract class ConverterBlock extends ConverterPlatform implements WirePort {
    protected static final EnumProperty<Direction> FRONT = BlockStateProperties.HORIZONTAL_FACING;
    protected static final BooleanProperty ENCODING = BooleanProperty.create("encoding");
    protected static final IntegerProperty POWER = BlockStateProperties.POWER;

    /** 默认从红石读入，等待放置后再采样 */
    protected ConverterBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(FRONT, Direction.NORTH);
        state = state.setValue(ENCODING, false);
        registerDefaultState(state.setValue(POWER, 0));
    }

    /** 读取所有蓝晶输入，返回要送出的红石强度 */
    protected abstract int encode(Level level, BlockPos pos, BlockState state);

    /** 单比特线路只区分有无信号，四位编译码器按端口取出对应的一位 */
    protected boolean decode(BlockState state, Direction face, int strength) {
        return strength > 0;
    }

    /** 先检查收发方向和连接面，再计算这一面的信号 */
    @Override
    public final boolean outputs(BlockState state, Direction face) {
        if (state.getValue(ENCODING) || !connects(state, face)) {
            return false;
        }
        return decode(state, face, state.getValue(POWER));
    }

    /** 玩家面朝的方向是设备正面 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FRONT, context.getHorizontalDirection());
    }

    /** 先撤销原方向的输出，等相邻线路更新后再从新输入端采样 */
    @Override
    Component changeMode(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState next = state.cycle(ENCODING).setValue(POWER, 0);
        level.setBlockAndUpdate(pos, next);
        notifyRedOutput(level, pos, state);
        SignalClock.request(level, pos, this);
        if (next.getValue(ENCODING)) {
            return Component.translatable("sapphirelogic.converter.encode");
        }
        return Component.translatable("sapphirelogic.converter.decode");
    }

    /** 放在已通电的线路旁也要主动计算一次 */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel && !old.is(this)) {
            SignalClock.request(level, pos, this);
        }
    }

    /** 只在数值改变时通知线路，避免无变化的循环更新 */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        SignalClock.due(level, pos, state, this);
    }

    /** 编码取各路蓝晶输入，译码只看红石触点对面的那一格 */
    @Override
    public BlockState sample(ServerLevel level, BlockPos pos, BlockState state) {
        int value;
        if (state.getValue(ENCODING)) {
            value = encode(level, pos, state);
        } else {
            value = readRedstone(level, pos, redSide(state));
        }
        return state.setValue(POWER, value);
    }

    /** 发布已算出的状态，沿用原有的强充能通知 */
    @Override
    public void publish(ServerLevel level, BlockPos pos, BlockState next) {
        level.setBlockAndUpdate(pos, next);
        notifyRedOutput(level, pos, next);
    }

    /** 编码模式才是红石信号源 */
    @Override
    public boolean isSignalSource(BlockState state) {
        return state.getValue(ENCODING);
    }

    /** 只向本机的红石触点输出 */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (isSignalSource(state) && direction.getOpposite() == redSide(state)) {
            return state.getValue(POWER);
        }
        return 0;
    }

    /** 输出端可以直接驱动相邻的实体方块 */
    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    /** 注册模型、存档和网络同步共用的三个属性 */
    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRONT, ENCODING, POWER);
    }

    /** 结构旋转时，整套端口随正面一起旋转 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
    }

    /** 镜像后按新的正面重新确定端口 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FRONT)));
    }

    /** 接线柱只把四位读数交给贴着它的触点，其他信号源仍按原版红石规则采样 */
    private int readRedstone(ServerLevel level, BlockPos pos, Direction side) {
        BlockPos source = pos.relative(side);
        if (!SapphireSignal.loaded(level, source)) {
            return 0;
        }
        BlockState input = level.getBlockState(source);
        if (input.getBlock() instanceof SignalPost) {
            return SignalPost.read(input, side.getOpposite());
        }
        if (input.is(Blocks.REDSTONE_WIRE)) {
            return input.getValue(BlockStateProperties.POWER);
        }
        return level.getSignal(source, side);
    }
}
