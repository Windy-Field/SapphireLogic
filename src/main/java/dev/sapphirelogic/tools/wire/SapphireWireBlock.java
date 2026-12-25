package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 地面上的蓝晶粉，借用原版红石线的几何规则，自己决定和谁连接 */
public final class SapphireWireBlock extends Block {
    // 单根逻辑线只有关和开两种状态，分别对应 0 和 1
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final Block redstone = Blocks.REDSTONE_WIRE;
    private final WireLayout layout = new WireLayout();

    /** 新铺设的蓝晶粉默认关闭，四周没有连接 */
    public SapphireWireBlock(BlockBehaviour.Properties properties) {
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

    /** 只提供弱充能，保留原版默认的零强充能和不吸附红石粉的行为 */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return SwitchSignals.output(state, level, pos, direction);
    }

    /** 各版的资源标识写法不同，接线规则共用同名的方块标签 */
    static TagKey<Block> blockTag(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, name);
        return TagKey.create(Registries.BLOCK, id);
    }

    /** 根据落点周围已有的蓝晶线决定初始形状 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return layout.connect(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    /** 底面支撑条件与原版红石粉保持一致，包括漏斗顶面 */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return redstone.defaultBlockState().canSurvive(level, pos);
    }

    /** 新放下的线可能接通原先断开的两段 */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (old.is(this) || level.isClientSide()) {
            return;
        }
        WireNetwork.updateNow(level, pos);

        // 新粉末立即通电时，原版发现状态被改过就会跳过邻居的外形更新
        BlockState placed = level.getBlockState(pos);
        if (placed.is(this) && placed != state) {
            placed.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
            placed.updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
        }
    }

    /** 开关、电源或逻辑门变化时，立即计算整条粉线的电平 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   Orientation orientation, boolean moved) {
        WireNetwork.updateNow(level, pos);
    }

    /** 拆除后分别更新各个分支，包括斜上方和斜下方 */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        WireNetwork.updateAround(level, pos);
    }

    /** 邻居变化时重新接线，失去支撑时由游戏处理拆除和掉落 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction side, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockState updated = layout.connect(state, level, pos);
        if (updated != state && level instanceof ServerLevel) {
            WireNetwork.markAround(level, pos);
        }
        return updated;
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
        SapphireDustAppearance.showGrain(state, level, pos, random);
    }

    /** 借用原版的四向连接属性计算选框，世界里的方块始终是蓝晶线 */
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

    /** 结构镜像时同样保留蓝晶线自己的方块身份 */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState shape = redstone.withPropertiesOf(state);
        return copyLayout(state, shape.mirror(mirror));
    }

    /** 原版红石线没有布尔开关，取回旋转或镜像结果时保留蓝晶线的开关 */
    private BlockState copyLayout(BlockState original, BlockState transformed) {
        BlockState result = withPropertiesOf(transformed);
        return result.setValue(POWERED, original.getValue(POWERED));
    }
}
