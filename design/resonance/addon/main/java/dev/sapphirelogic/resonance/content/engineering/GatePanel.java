package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 仅在闸板降下时挡水。位置写在方块状态内，所以拆除时不会误删别人的水闸 */
public final class GatePanel extends Block {
    private static final int OWNER_CHECK = 80;
    private static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, 2);
    private static final IntegerProperty ROW = IntegerProperty.create("row", 1, 2);
    private static final BooleanProperty SOURCE = BooleanProperty.create("source");
    private static final VoxelShape ALONG_X = Block.box(0, 0, 5.5, 16, 16, 10.5);
    private static final VoxelShape ALONG_Z = Block.box(5.5, 0, 0, 10.5, 16, 16);
    private static GatePanel panel;

    /** 没有物品形态，挡水片统一随卷闸机装拆 */
    private GatePanel(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 注册技术方块，视图由上方卷轴统一绘制 */
    public static void register() {
        var key = ResourceKey.create(Registries.BLOCK, ValleyBlocks.id("gate_panel"));
        var properties = BlockBehaviour.Properties.of().setId(key);
        properties.strength(-1, 100);
        properties.noLootTable();
        properties.noOcclusion();
        properties.sound(BlockSoundSets.WOOD);
        properties.pushReaction(PushReaction.IMMOVEABLE);
        panel = Registry.register(BuiltInRegistries.BLOCK, key, new GatePanel(properties));
    }

    /** 保存原有的静水源，流动水打开时交由相邻的水自然补入 */
    static void close(ServerLevel level, BlockPos pos, Direction face, int column, int row) {
        var current = level.getBlockState(pos);
        if (!current.isAir() && !current.is(Blocks.WATER)) {
            return;
        }
        var state = panel.defaultBlockState().setValue(MachineBlock.FRONT, face);
        state = state.setValue(COLUMN, column + 1).setValue(ROW, row);
        state = state.setValue(SOURCE, current.getFluidState().isSource());
        level.setBlock(pos, state, Block.UPDATE_ALL);
    }

    /** 只恢复原本属于控制器的格子，不替换玩家后来放下的方块 */
    static void open(ServerLevel level, BlockPos pos, BlockPos controller) {
        BlockState state = level.getBlockState(pos);
        if (!belongsTo(state, pos, controller)) {
            return;
        }
        BlockState replacement = Blocks.AIR.defaultBlockState();
        if (state.getValue(SOURCE)) {
            replacement = Blocks.WATER.defaultBlockState();
        }
        level.setBlock(pos, replacement, Block.UPDATE_ALL);
    }

    /** 需要同时匹配行、列和控制器坐标 */
    static boolean belongsTo(BlockState state, BlockPos pos, BlockPos controller) {
        return state.is(panel) && owner(state, pos).equals(controller);
    }

    /** 从闸板反向查找上方的卷轴位置 */
    private static BlockPos owner(BlockState state, BlockPos pos) {
        Direction side = state.getValue(MachineBlock.FRONT).getCounterClockWise();
        BlockPos center = pos.relative(side, 1 - state.getValue(COLUMN));
        return center.above(state.getValue(ROW));
    }

    /** 右键水中的挡板同样能操作上方的控制器 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        var center = owner(state, pos);
        if (level instanceof ServerLevel server && !player.isSpectator() && SapphireSignal.loaded(server, center)) {
            if (server.getBlockEntity(center) instanceof GateUnit gate) {
                gate.operate(server, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** 在原版区块边界上，控制器和挡板可能分开卸载 */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, OWNER_CHECK);
        }
    }

    /** 只核对本片的主人。主人区块暂不可用时等待，避免拆错正常水闸 */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos center = owner(state, pos);
        if (SapphireSignal.loaded(level, center)) {
            if (!(level.getBlockEntity(center) instanceof GateUnit gate) || gate.front() != state.getValue(MachineBlock.FRONT)) {
                open(level, pos, center);
                return;
            }
        }
        level.scheduleTick(pos, this, OWNER_CHECK);
    }

    /** 碰撞厚度和木板相同 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(MachineBlock.FRONT).getAxis() == Direction.Axis.Z) {
            return ALONG_X;
        }
        return ALONG_Z;
    }

    /** 关闭时也只绘制一份木板，避免静态模型和活动部件互相闪烁 */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** 这四个属性足以在重进世界后恢复水源与所属控制器 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MachineBlock.FRONT, COLUMN, ROW, SOURCE);
    }
}
