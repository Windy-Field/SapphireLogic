package dev.rubylogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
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
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 地面上的红晶粉，借用原版红石线的几何规则，自己决定和谁连接 */
public final class RubyWireBlock extends Block {
    // 单根逻辑线只有关和开两种状态，分别对应 0 和 1
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final Block redstone = Blocks.REDSTONE_WIRE;
    private final WireLayout layout = new WireLayout();

    /** 新铺设的红晶粉默认关闭，四周没有连接 */
    public RubyWireBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState dot = defaultBlockState().setValue(POWERED, false);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            dot = dot.setValue(RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(direction), RedstoneSide.NONE);
        }
        registerDefaultState(dot);
    }

    /** 四个方向决定形状，开关单独决定显示效果 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RedstoneWireBlock.NORTH, RedstoneWireBlock.EAST, RedstoneWireBlock.SOUTH, RedstoneWireBlock.WEST);
        builder.add(POWERED);
    }

    /** 根据落点周围已有的红晶线决定初始形状 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return layout.connect(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    /** 底面支撑条件与原版红石粉保持一致，包括漏斗顶面 */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return redstone.defaultBlockState().canSurvive(level, pos);
    }

    /** 邻居变化时重新接线，失去支撑时由游戏处理拆除和掉落 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction side, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return layout.connect(state, level, pos);
    }

    /** 台阶上下两段线斜对着，普通的六面更新无法直接通知对方 */
    @Override
    protected void updateIndirectNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos,
                                                 int flags, int limit) {
        layout.notifySteps(state, level, pos, flags, limit);
    }

    /** 原版客户端负责挑选附近的方块播放粒子，无需服务器定时更新线路 */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        RubyDustAppearance.showGrain(state, level, pos, random);
    }

    /** 借用原版的四向连接属性计算选框，世界里的方块始终是红晶线 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState shape = redstone.withPropertiesOf(state);
        return shape.getShape(level, pos, context);
    }

    /** 结构旋转时，取回原版计算好的四个方向 */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState shape = redstone.withPropertiesOf(state);
        return copyLayout(state, shape.rotate(rotation));
    }

    /** 结构镜像时同样保留红晶线自己的方块身份 */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState shape = redstone.withPropertiesOf(state);
        return copyLayout(state, shape.mirror(mirror));
    }

    /** 原版红石线没有布尔开关，取回旋转或镜像结果时保留红晶线的开关 */
    private BlockState copyLayout(BlockState original, BlockState transformed) {
        BlockState result = withPropertiesOf(transformed);
        return result.setValue(POWERED, original.getValue(POWERED));
    }
}
