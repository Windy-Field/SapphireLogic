package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.wire.SapphireDustAppearance;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.ToIntFunction;

/** 沿用原版火把的延时与高频熄灭规则，只在蓝晶网络中反相 */
public final class SapphireTorch extends MountedTorch implements WirePort {
    private static final int LIGHT = 7;

    /** 朝向表示火把从支撑面向外伸出的方向 */
    private SapphireTorch(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** 先试玩家点击的面，再尝试其他有支撑的方向，禁止倒挂 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction back : context.getNearestLookingDirections()) {
            if (back == Direction.UP) {
                continue;
            }
            BlockState state = defaultBlockState().setValue(BlockStateProperties.FACING, back.getOpposite());
            if (canSurvive(state, level, pos)) {
                return state.setValue(LIT, !hasNeighborSignal(level, pos, state));
            }
        }
        return null;
    }

    /** 背面是支撑方块，不能让火把向自己的输入端供电 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        return face != supportSide(state);
    }

    /** 只有亮起的火把才向其余各面输出 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return connects(state, face) && state.getValue(LIT);
    }

    /** 原版延时更新时只检查蓝晶输入 */
    @Override
    protected boolean hasNeighborSignal(Level level, BlockPos pos, BlockState state) {
        return TorchInputs.powered(level, pos, supportSide(state));
    }

    /** 红石粉既不吸附也不读取蓝晶火把 */
    @Override
    public boolean isSignalSource(BlockState state) {
        return false;
    }

    /** 不给红石电路提供弱充能 */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    /** 不让火把上方的实体方块给红石粉供电 */
    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    /** 同一个方块同时记录安装方向和亮灭状态 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, BlockStateProperties.FACING);
    }

    /** 地面检查中心支撑，墙面检查安装面是否坚固 */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(BlockStateProperties.FACING);
        if (face == Direction.UP) {
            return Block.canSupportCenter(level, pos.below(), Direction.UP);
        }
        BlockPos support = pos.relative(face.getOpposite());
        return face != Direction.DOWN && level.getBlockState(support).isFaceSturdy(level, support, face);
    }

    /** 借用对应安装方向的原版选框，墙上的火把也能准确选中 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction face = state.getValue(BlockStateProperties.FACING);
        BlockState shape = Blocks.TORCH.defaultBlockState();
        if (face.getAxis().isHorizontal()) {
            shape = Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face);
        }
        return shape.getShape(level, pos, context);
    }

    /** 蓝色粒子跟随火把顶端，断电时不显示 */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            SapphireDustAppearance.torchParticle(level, pos, supportSide(state), random);
        }
    }

    /** 结构旋转时保留火把的亮灭状态 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Direction face = state.getValue(BlockStateProperties.FACING);
        return state.setValue(BlockStateProperties.FACING, rotation.rotate(face));
    }

    /** 镜像时让火把继续贴着对应的墙面 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(BlockStateProperties.FACING, mirror.mirror(state.getValue(BlockStateProperties.FACING)));
    }

    /** 返回从火把指向支撑方块的方向 */
    static Direction supportSide(BlockState state) {
        return state.getValue(BlockStateProperties.FACING).getOpposite();
    }

    /** 由原有的方块清单负责注册，亮度跟随亮灭状态 */
    public static final class Factory implements PlacedBlockFactory, ToIntFunction<BlockState> {
        /** 为亮起的火把启用照明 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            properties.lightLevel(this);
            return new SapphireTorch(properties);
        }

        /** 地面和墙面火把共用七级光照 */
        @Override
        public int applyAsInt(BlockState state) {
            if (state.getValue(LIT)) {
                return LIGHT;
            }
            return 0;
        }
    }
}
