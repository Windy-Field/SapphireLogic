package dev.sapphirelogic.content.converter;

import dev.sapphirelogic.tools.converter.ConverterBlock;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.port.CableBook;
import dev.sapphirelogic.tools.port.Socket;
import dev.sapphirelogic.tools.port.SocketDevice;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** 红石接线端子在原版红石和金色总线之间传递完整的 0～15 数值 */
public final class RedstoneJack extends ConverterBlock implements SocketDevice {
    /** 默认安装在地面，墙面和顶面根据实际点击位置决定 */
    private RedstoneJack(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
    }

    /** 金色插头位于底座朝外的一面 */
    @Override
    public List<Socket> sockets(BlockState state) {
        Vec3 center = new Vec3(0.5, 0.5, 0.5);
        Vec3 tip = center.relative(support(state), 4.0 / 16);
        boolean input = state.getValue(ENCODING);
        Socket bus = new Socket("BUS", input, Socket.BUS, state.getValue(POWER), null, tip);
        return List.of(bus);
    }

    /** 端子的金口与红石端方向相反 */
    @Override
    protected String modeKey(boolean encoding) {
        if (encoding) {
            return "sapphirelogic.port.to_red";
        }
        return "sapphirelogic.port.to_bus";
    }

    /** 端子只接总线和红石，不自动接蓝晶粉 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        return false;
    }

    /** 红石从背后接入，挂墙时就是支撑它的方块 */
    @Override
    protected Direction redSide(BlockState state) {
        return state.getValue(FRONT).getOpposite();
    }

    /** 从总线读出原始值，没有接线时输出零 */
    @Override
    protected int encode(Level level, BlockPos pos, BlockState state) {
        int value = CableBook.input(level, pos, Direction.UP);
        return Math.max(0, value);
    }

    /** 端子没有单比特输出 */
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
        builder.add(BlockStateProperties.ATTACH_FACE);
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
        return redSide(state);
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
