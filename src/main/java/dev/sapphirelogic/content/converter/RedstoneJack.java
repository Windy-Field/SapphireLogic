package dev.sapphirelogic.content.converter;

import dev.sapphirelogic.tools.converter.ConverterBlock;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.port.CableBook;
import dev.sapphirelogic.tools.port.Socket;
import dev.sapphirelogic.tools.port.SwitchableSocket;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** 同一块端子可用于红石或蓝晶线路，四边和底面接外部信号，中心接独立线 */
public final class RedstoneJack extends ConverterBlock implements SwitchableSocket {
    private static final BooleanProperty SAPPHIRE = BooleanProperty.create("sapphire");

    /** 默认安装在地面，墙面和顶面根据实际点击位置决定 */
    private RedstoneJack(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState floor = defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        registerDefaultState(floor.setValue(SAPPHIRE, false));
    }

    /** 潜行右键只换材料，保留原来的收发方向 */
    @Override
    public void switchMaterial(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        changeMode(level, pos, state, state.cycle(SAPPHIRE), player);
    }

    /** 两种线使用不同端口名，换材料后旧连接失效，不能把四位信号送进一位线 */
    @Override
    public List<Socket> sockets(BlockState state) {
        Vec3 center = new Vec3(0.5, 0.5, 0.5);
        Vec3 tip = center.relative(support(state), 4.0 / 16);
        boolean input = state.getValue(ENCODING);
        if (state.getValue(SAPPHIRE)) {
            Socket bit = Socket.bit("BIT", input, state.getValue(POWER) > 0, null, tip);
            return List.of(bit);
        }
        Socket bus = new Socket("BUS", input, Socket.BUS, state.getValue(POWER), null, tip);
        return List.of(bus);
    }

    /** 提示玩家当前材料和传输方向 */
    @Override
    protected String modeKey(BlockState state) {
        boolean input = state.getValue(ENCODING);
        if (state.getValue(SAPPHIRE)) {
            if (input) {
                return "sapphirelogic.port.to_blue";
            }
            return "sapphirelogic.port.to_bit";
        }
        if (input) {
            return "sapphirelogic.port.to_red";
        }
        return "sapphirelogic.port.to_bus";
    }

    /** 四边贴粉，底面与安装端子的器件相接。墙装时保留原来的朝外蓝晶连接 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        if (!state.getValue(SAPPHIRE)) {
            return false;
        }
        return onBoard(state, face) || state.getValue(BlockStateProperties.ATTACH_FACE) == AttachFace.WALL;
    }

    /** 收线端把单比特信号送到相邻的蓝晶粉或指示灯 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return connects(state, face) && state.getValue(ENCODING) && state.getValue(POWER) > 0;
    }

    /** 发线端从对应的地面线路读取数值，红石强度原样保留 */
    @Override
    protected int readExternal(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getValue(SAPPHIRE)) {
            return super.readExternal(level, pos, state);
        }
        for (Direction side : Direction.values()) {
            if (connects(state, side) && SapphireSignal.read(level, pos, side)) {
                return 1;
            }
        }
        return 0;
    }

    /** 蓝晶模式不能给原版元件供电 */
    @Override
    protected boolean isSignalSource(BlockState state) {
        return !state.getValue(SAPPHIRE) && super.isSignalSource(state);
    }

    /** 红石和蓝晶共用底板的四边与底面，换模式后两种信号不会互通 */
    @Override
    protected boolean hasRedPort(BlockState state, Direction side) {
        return !state.getValue(SAPPHIRE) && onBoard(state, side);
    }

    /** 地面安装时底面朝下，贴墙时底面朝墙，倒装时底面朝上 */
    @Override
    protected Direction redSide(BlockState state) {
        return support(state);
    }

    /** 除了朝外的面板，其他五个面都可以与相邻方块交换信号 */
    private boolean onBoard(BlockState state, Direction side) {
        return side != support(state).getOpposite();
    }

    /** 端子只负责传输，不额外等待转换器的游戏刻 */
    @Override
    protected void requestUpdate(ServerLevel level, BlockPos pos, BlockState state) {
        refresh(level, pos, state);
    }

    /** 从总线读出原始值，没有接线时输出零 */
    @Override
    protected int encode(Level level, BlockPos pos, BlockState state) {
        int value = CableBook.input(level, pos, Direction.UP);
        return Math.max(0, value);
    }

    /** 端子只传递同种信号，不做红蓝转换 */
    @Override
    protected boolean decode(BlockState state, Direction face, int strength) {
        return false;
    }

    /** 根据点击的支撑面确定安装方向 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        BlockState state = super.getStateForPlacement(context);
        if (face == Direction.UP) {
            return state;
        }
        if (face == Direction.DOWN) {
            return state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.CEILING);
        }
        state = state.setValue(FRONT, face);
        return state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL);
    }

    /** 增加与拉杆相同的安装面属性 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.ATTACH_FACE, SAPPHIRE);
    }

    /** 根据安装方向旋转厚度为四像素的选框 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction side = support(state);
        int x = 8 + 6 * side.getStepX();
        int y = 8 + 6 * side.getStepY();
        int z = 8 + 6 * side.getStepZ();
        int width = 6 - 4 * Math.abs(side.getStepX());
        int height = 6 - 4 * Math.abs(side.getStepY());
        int depth = 6 - 4 * Math.abs(side.getStepZ());
        return Block.box(x - width, y - height, z - depth, x + width, y + height, z + depth);
    }

    /** 检查端子背后是否仍有支撑 */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return FaceAttachedHorizontalDirectionalBlock.canAttach(level, pos, support(state));
    }

    /** 支撑拆除时由原版处理掉落 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction side, BlockPos next, BlockState neighbor, RandomSource random) {
        if (side == support(state) && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** 返回从端子指向支撑面的方向 */
    private Direction support(BlockState state) {
        AttachFace face = state.getValue(BlockStateProperties.ATTACH_FACE);
        if (face == AttachFace.FLOOR) {
            return Direction.DOWN;
        }
        if (face == AttachFace.CEILING) {
            return Direction.UP;
        }
        return state.getValue(FRONT).getOpposite();
    }

    /** 在注册阶段实例化端子 */
    public static final class Factory implements PlacedBlockFactory {
        /** 使用方块清单中定义的属性 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            return new RedstoneJack(properties);
        }
    }
}
