package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/** 机壳只定义朝向、外观和玩家操作，工作和动画分别留给服务端和客户端 */
public class MachineBlock extends BaseEntityBlock implements WirePort {
    public static final EnumProperty<Direction> FRONT = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    public static final int INCOMPLETE = 0;
    public static final int IDLE = 1;
    public static final int FORWARD = 2;
    public static final int BACKWARD = 3;
    private final MachineModule module;

    /** 初放时等待一次结构检查，再决定是否工作 */
    public MachineBlock(MachineModule module, BlockBehaviour.Properties properties) {
        super(properties);
        this.module = module;
        BlockState initial = defaultBlockState().setValue(FRONT, Direction.NORTH);
        registerDefaultState(initial.setValue(STAGE, INCOMPLETE));
    }

    /** 空手操作控制器或取出加工物 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof MachineEntity unit) {
            if (!player.isSpectator()) {
                unit.operate(server, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** 允许正常放置框架方块，只有加工机能识别的输入才会被截获 */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!player.isSpectator() && level.getBlockEntity(pos) instanceof FeedPort unit) {
            if (unit.accepts(stack)) {
                if (level instanceof ServerLevel) {
                    unit.insert(player, stack);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    /** 机械是执行器，只读取电平，不把红石与蓝晶线路接通 */
    @Override
    public boolean outputs(BlockState state, Direction side) {
        return false;
    }

    /** 玩家放下时能看到正面 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FRONT, context.getHorizontalDirection().getOpposite());
    }

    /** 将即时邻居变化交给工作单元，避免同一次更新反复扫描结构 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof MachineEntity unit) {
            unit.invalidate();
        }
    }

    /** 将朝向与运转状态写入世界方块 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRONT, STAGE);
    }

    /** 结构旋转时正面随之转向 */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
    }

    /** 镜像后的正面仍与轴的方向一致 */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FRONT)));
    }

    /** 查找这个方块对应的存档类型 */
    public BlockEntityType<MachineEntity> type() {
        return module.type();
    }

    /** 同一机型的每个实例独立保存转动进度和操作状态 */
    @Override
    public MachineEntity newBlockEntity(BlockPos pos, BlockState state) {
        return module.createUnit(pos, state);
    }

    /** 客户端渲染只做插值，加工和交互仅由服务器判定 */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, module.type(), MachineEntity::tick);
    }
}
