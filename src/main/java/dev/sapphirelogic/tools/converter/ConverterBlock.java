package dev.sapphirelogic.tools.converter;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.port.CableBook;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/** 双向接口共用的放置、模式切换和信号更新。编码时蓝晶输入，译码时红石输入 */
public abstract class ConverterBlock extends Block implements WirePort {
    protected static final EnumProperty<Direction> FRONT = BlockStateProperties.HORIZONTAL_FACING;
    protected static final BooleanProperty ENCODING = BooleanProperty.create("encoding");
    protected static final IntegerProperty POWER = BlockStateProperties.POWER;
    private static final int DELAY = 1;

    /** 默认从红石读入，等待放置后再采样 */
    protected ConverterBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(FRONT, Direction.NORTH);
        state = state.setValue(ENCODING, false);
        registerDefaultState(state.setValue(POWER, 0));
    }

    /** 返回红石接口在方块上的实际位置 */
    protected abstract Direction redSide(BlockState state);

    /** 读取所有蓝晶输入，返回要送出的红石强度 */
    protected abstract int encode(Level level, BlockPos pos, BlockState state);

    /** 按指定蓝晶端口解释红石强度 */
    protected abstract boolean decode(BlockState state, Direction face, int strength);

    /** 只有译码时才允许从蓝晶端口向外供电 */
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

    /** 右键先清空原方向的信号，下一刻再从新输入端读数 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                              Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel) {
            BlockState next = state.cycle(ENCODING).setValue(POWER, 0);
            level.setBlockAndUpdate(pos, next);
            notifyRedOutput(level, pos, state);
            level.scheduleTick(pos, this, DELAY);
            if (player instanceof ServerPlayer) {
                ServerPlayer user = (ServerPlayer) player;
                String key = modeKey(next.getValue(ENCODING));
                user.sendOverlayMessage(Component.translatable(key));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** 提示转换方向，专用接线端子可提供自己的描述 */
    protected String modeKey(boolean encoding) {
        if (encoding) {
            return "sapphirelogic.converter.encode";
        }
        return "sapphirelogic.converter.decode";
    }

    /** 放在已通电的线路旁也要主动计算一次 */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide() && !old.is(this)) {
            level.scheduleTick(pos, this, DELAY);
        }
    }

    /** 使用游戏刻合并同一时刻的多次邻居通知 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   Orientation orientation, boolean moved) {
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, DELAY);
        }
    }

    /** 只在数值改变时通知线路，避免无变化的循环更新 */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int value;
        if (state.getValue(ENCODING)) {
            value = encode(level, pos, state);
        } else {
            value = readRedstone(level, pos, redSide(state));
        }
        if (state.getValue(POWER) != value) {
            level.setBlockAndUpdate(pos, state.setValue(POWER, value));
            notifyRedOutput(level, pos, state);
        }
    }

    /** 拆除后让被强充能的方块也通知周围元件 */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        notifyRedOutput(level, pos, state);
    }

    /** 编码模式才是红石信号源 */
    @Override
    protected boolean isSignalSource(BlockState state) {
        return state.getValue(ENCODING);
    }

    /** 红石粉从邻格朝设备查询连接，方向与设备端口相反 */
    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        Direction port = redSide(state);
        return port.getAxis().isHorizontal() && direction == port.getOpposite();
    }

    /** 只向红石接口输出，不能从侧面或顶面漏出信号 */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (isSignalSource(state) && direction == redSide(state).getOpposite()) {
            if (level instanceof ServerLevel && CableBook.isolated((ServerLevel) level, pos, redSide(state))) {
                return 0;
            }
            return state.getValue(POWER);
        }
        return 0;
    }

    /** 输出端可以直接驱动相邻的实体方块 */
    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    /** 注册模型、存档和网络同步共用的三个属性 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRONT, ENCODING, POWER);
    }

    /** 结构旋转时，整套端口随正面一起旋转 */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
    }

    /** 镜像后按新的正面重新确定端口 */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FRONT)));
    }

    /** 红石粉不会向上供电，所以底面直接读取粉末保存的强度 */
    private int readRedstone(ServerLevel level, BlockPos pos, Direction side) {
        int bus = CableBook.input(level, pos, side);
        if (bus >= 0) {
            return bus;
        }
        BlockPos source = pos.relative(side);
        if (!SapphireSignal.loaded(level, source)) {
            return 0;
        }
        BlockState input = level.getBlockState(source);
        if (input.is(Blocks.REDSTONE_WIRE)) {
            return input.getValue(RedstoneWireBlock.POWER);
        }
        return level.getSignal(source, side);
    }

    /** 相邻格已经收到常规更新，这里补上强充能方块另一侧的通知 */
    private void notifyRedOutput(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(ENCODING)) {
            Direction side = redSide(state);
            level.updateNeighborsAtExceptFromFacing(pos.relative(side), this, side.getOpposite(), null);
        }
    }
}
