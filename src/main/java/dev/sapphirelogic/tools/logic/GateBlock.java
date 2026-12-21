package dev.sapphirelogic.tools.logic;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.port.Socket;
import dev.sapphirelogic.tools.port.SocketDevice;
import java.util.ArrayList;
import java.util.List;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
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
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 一格内的逻辑门，从输入触点读取相邻蓝晶线或上一个门的输出 */
public final class GateBlock extends Block implements WirePort, SocketDevice {
    private static final EnumProperty<Direction> FRONT = BlockStateProperties.HORIZONTAL_FACING;
    private static final BooleanProperty ON = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 2.25, 15);
    private static final int DELAY = 1;
    private final GateLogic logic;

    /** 底板和触点合计三像素高，朝向指向输出端 */
    GateBlock(BlockBehaviour.Properties properties, GateLogic logic) {
        super(properties);
        this.logic = logic;
        BlockState state = defaultBlockState().setValue(FRONT, Direction.NORTH);
        registerDefaultState(state.setValue(ON, false));
    }

    /** 只有需要区分左右输入的门才显示接线插口 */
    @Override
    public List<Socket> sockets(BlockState state) {
        if (logic.inputCount() == 1) {
            return List.of();
        }
        Direction front = state.getValue(FRONT);
        Socket left = Socket.bit("A", true, false, front.getCounterClockWise(), Socket.top(front, 2.5, 2.125, 8));
        Socket right = Socket.bit("B", true, false, front.getClockWise(), Socket.top(front, 13.5, 2.125, 8));
        return List.of(left, right);
    }

    /** 旧线可以继续传输和拆除，粉末选点时不会读到这些旧触点 */
    @Override
    public List<Socket> existingSockets(BlockState state) {
        Direction front = state.getValue(FRONT);
        Socket output = Socket.bit("Y", false, state.getValue(ON), front, Socket.top(front, 8, 2.25, 2.5));
        if (logic.inputCount() == 1) {
            Socket rear = Socket.bit("A", true, false, front.getOpposite(), Socket.top(front, 8, 2, 13.5));
            return List.of(rear, output);
        }
        List<Socket> existing = new ArrayList<>(sockets(state));
        existing.add(output);
        return existing;
    }

    /** 单输入门沿前后方向接线，双输入门接左右两侧和正面 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        Direction front = state.getValue(FRONT);
        if (logic.inputCount() == 1) {
            return face == front || face == front.getOpposite();
        }
        return face.getAxis().isHorizontal() && face != front.getOpposite();
    }

    /** 只从正面的触点向相邻的逻辑门提供结果 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return state.getValue(FRONT) == face && state.getValue(ON);
    }

    /** 放置时输出端指向玩家面朝的方向，立即读取输入 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction front = context.getHorizontalDirection();
        BlockState state = defaultBlockState().setValue(FRONT, front);
        boolean result = evaluate(context.getLevel(), context.getClickedPos(), state);
        return state.setValue(ON, result);
    }

    /** 邻居变化时延后一个游戏刻计算，避免门之间递归更新 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   Orientation orientation, boolean moved) {
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, DELAY);
        }
    }

    /** 只有输出改变时才通知其他方块 */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean result = evaluate(level, pos, state);
        if (result != state.getValue(ON)) {
            level.setBlockAndUpdate(pos, state.setValue(ON, result));
        }
    }

    /** 保存旋转方向和二值输出 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRONT, ON);
    }

    /** 薄板的选框与输出指示灯等高 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** 和原版中继器使用相同的底面支撑条件 */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Blocks.REPEATER.defaultBlockState().canSurvive(level, pos);
    }

    /** 支撑消失时由原版掉落处理返还对应的逻辑门 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction side, BlockPos next,
                                     BlockState neighbor, RandomSource random) {
        if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** 结构旋转时同步旋转输出端 */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
    }

    /** 镜像结构时同步改变输出方向 */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FRONT)));
    }

    /** 按底板上的触点读取信号，运算规则与装配台预览共用 */
    private boolean evaluate(Level level, BlockPos pos, BlockState state) {
        Direction front = state.getValue(FRONT);
        boolean[] inputs = new boolean[logic.inputCount()];
        if (inputs.length == 1) {
            inputs[0] = SapphireSignal.read(level, pos, front.getOpposite());
        } else {
            inputs[0] = SapphireSignal.read(level, pos, front.getCounterClockWise());
            inputs[1] = SapphireSignal.read(level, pos, front.getClockWise());
        }
        return logic.evaluate(inputs);
    }
}
