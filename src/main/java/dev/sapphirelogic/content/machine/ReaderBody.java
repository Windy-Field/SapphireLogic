package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.Block;

/** 正面蓝灯是唯一输出，原版红石不会从机身读到信号 */
abstract class ReaderBody extends BaseEntityBlock implements WirePort {
    static final EnumProperty<Direction> FRONT = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty POWER = BlockStateProperties.POWERED;
    public static final BooleanProperty LOADED = BooleanProperty.create("loaded");
    public static final IntegerProperty HEAD = IntegerProperty.create("head", 0, TapeCode.LENGTH - 1);

    /** 刚放下的机器没有纸带，输出为零 */
    protected ReaderBody(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState idle = defaultBlockState().setValue(FRONT, Direction.NORTH);
        idle = idle.setValue(POWER, false).setValue(LOADED, false);
        registerDefaultState(idle.setValue(HEAD, 0));
    }

    /** 正面朝向放置机器的玩家 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FRONT, context.getHorizontalDirection().getOpposite());
    }

    /** 顶部纸带和侧边装饰都不是接线端 */
    @Override
    public boolean connects(BlockState state, Direction side) {
        return side == state.getValue(FRONT);
    }

    /** 只让蓝晶网络读取实际输出的那一面 */
    @Override
    public boolean outputs(BlockState state, Direction side) {
        return connects(state, side) && state.getValue(POWER);
    }

    /** 普通右键打开机器，潜行空手右键快速启停 */
    protected InteractionResult open(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ReaderEntity reader) {
            if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && !player.isSpectator()) {
                reader.press(ReaderMenu.PLAY, player);
            } else {
                player.openMenu(reader);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** 给原版的保存、旋转与模型系统声明必要状态 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRONT, POWER, LOADED, HEAD);
    }

    /** 为每一台机器建立独立的纸带槽与时钟 */
    @Override
    public ReaderEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReaderEntity(pos, state);
    }

    /** 只在服务端驱动时钟，客户端靠方块状态和菜单同步 */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ReaderModule.ENTITY, ReaderEntity::tick);
    }

    /** 结构旋转时输出方向跟随机身 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
    }

    /** 镜像放置时保持接线端和面板一致 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FRONT)));
    }
}
