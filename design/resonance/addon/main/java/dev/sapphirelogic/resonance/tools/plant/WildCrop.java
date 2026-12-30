package dev.sapphirelogic.resonance.tools.plant;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 幼苗、成株、成熟三阶段，采收后保留成株，挖走则获得整株 */
public final class WildCrop extends VegetationBlock implements BonemealableBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final int RIPE = 2;
    private static final VoxelShape[] OUTLINE = {
            Block.column(8, 0, 6), Block.column(11, 0, 11), Block.column(13, 0, 16)
    };
    private final PlantModule plant;

    /** 野外模板可指定成熟度，玩家放下的默认为幼苗 */
    public WildCrop(BlockBehaviour.Properties properties, PlantModule plant) {
        super(properties);
        this.plant = plant;
        registerDefaultState(defaultBlockState().setValue(AGE, 0));
    }

    /** 点击成熟植株摘取一份可再种的材料，空手即可操作 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < RIPE) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && level.getBlockState(pos) == state) {
            server.setBlock(pos, state.setValue(AGE, RIPE - 1), Block.UPDATE_CLIENTS);
            Block.popResource(server, pos, new ItemStack(this));
            server.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.7F, 1.15F);
            server.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** 成熟后无需继续接收随机刻 */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < RIPE;
    }

    /** 只在随机刻检查当前植物的光线或水源 */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int interval = plant.growthInterval(level, pos);
        if (interval > 0 && random.nextInt(interval) == 0) {
            advance(level, pos, state);
        }
    }

    /** 施肥和生物授粉共用一次生长，防止把刚被采走的植物放回来 */
    public boolean advance(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state || state.getValue(AGE) >= RIPE) {
            return false;
        }
        var next = state.setValue(AGE, state.getValue(AGE) + 1);
        return level.setBlock(pos, next, Block.UPDATE_CLIENTS);
    }

    /** 成熟后不再消耗骨粉 */
    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return state.getValue(AGE) < RIPE;
    }

    /** 玩家或发射器施肥时保证前进一级 */
    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    /** 施肥可以跳过当天不合适的生长条件 */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        advance(level, pos, state);
    }

    /** 准星选框跟随植株高度 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE[state.getValue(AGE)];
    }

    /** 三种外观共用一个与存档同步的年龄字段 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }
}
