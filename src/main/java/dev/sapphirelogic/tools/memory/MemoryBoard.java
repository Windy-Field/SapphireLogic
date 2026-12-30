package dev.sapphirelogic.tools.memory;

import dev.sapphirelogic.tools.signal.SignalClock;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 一位 D 触发器的机身，数据、上次时钟和两个接缝都保存在方块状态中 */
public abstract class MemoryBoard extends Block implements WirePort {
    public static final EnumProperty<Direction> FRONT = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OUTPUT = BlockStateProperties.POWERED;
    public static final BooleanProperty CLOCKED = BooleanProperty.create("clocked");
    public static final BooleanProperty LEFT = BooleanProperty.create("joined_left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("joined_right");
    private static final VoxelShape BOARD = Block.box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape CRYSTAL = Block.box(5, 3, 5, 11, 6, 11);
    private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(BOARD, CRYSTAL);

    /** 新板默认为零，紧挨另一块板放下时保持独立 */
    protected MemoryBoard(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState initial = defaultBlockState().setValue(FRONT, Direction.NORTH);
        initial = initial.setValue(OUTPUT, false);
        initial = initial.setValue(CLOCKED, false);
        initial = initial.setValue(LEFT, false);
        registerDefaultState(initial.setValue(RIGHT, false));
    }

    /** 拼接处不再是外部端口，不能用粉线给中间某一位单独送时钟 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        Direction front = state.getValue(FRONT);
        if (face.getAxis() == front.getAxis()) {
            return true;
        }
        if (face == front.getCounterClockWise()) {
            return !state.getValue(LEFT);
        }
        return face == front.getClockWise() && !state.getValue(RIGHT);
    }

    /** 只从正面输出保存的值，侧面的控制信号不会传给相邻器件 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return face == state.getValue(FRONT) && state.getValue(OUTPUT);
    }

    /** 按逻辑门的习惯，输出指向玩家放置时面朝的方向 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FRONT, context.getHorizontalDirection());
    }

    /** 放到已有时钟旁时先记住当前电平，避免把高电平当成新脉冲 */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (level instanceof ServerLevel server && !old.is(this)) {
            SignalClock.registers(server).reconnect(pos);
        }
    }

    /** 同一刻收到多个接头的变化通知时，只采样一次 */
    protected void request(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            SignalClock.registers(server).request(pos);
        }
    }

    /** 失去支撑时掉落，移走一位时只打开与它相邻的接缝 */
    protected BlockState adjust(BlockState state, Direction side, BlockState neighbor, LevelReader level, BlockPos pos) {
        if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        Direction front = state.getValue(FRONT);
        if (neighbor.is(this) && neighbor.getValue(FRONT) == front) {
            return state;
        }
        if (side == front.getCounterClockWise()) {
            return state.setValue(LEFT, false);
        }
        if (side == front.getClockWise()) {
            return state.setValue(RIGHT, false);
        }
        return state;
    }

    /** 存档和结构模板需要保留这五项属性 */
    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRONT, OUTPUT, CLOCKED, LEFT, RIGHT);
    }

    /** 四个触点与中央晶体使用各自的实际高度 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** 与现有逻辑门共用原版中继器的底面支撑条件 */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Blocks.REPEATER.defaultBlockState().canSurvive(level, pos);
    }

    /** 旋转整排时左右关系不变 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
    }

    /** 镜像会交换左右接缝，数据仍属于原来的那一位 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        BlockState reflected = rotate(state, mirror.getRotation(state.getValue(FRONT)));
        reflected = reflected.setValue(LEFT, state.getValue(RIGHT));
        return reflected.setValue(RIGHT, state.getValue(LEFT));
    }
}
