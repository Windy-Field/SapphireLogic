package dev.sapphirelogic.tools.ore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** 敲击、使用或踩踏时亮起。经验和精准采集由原版经验方块处理 */
final class ReactiveOreBlock extends DropExperienceBlock {
    private static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final double PARTICLE_DISTANCE = 9.0 / 16;
    private final DustParticleOptions dust;

    /** 每个矿种使用自己的粒子颜色，挖掘经验为 1 到 5 */
    ReactiveOreBlock(BlockBehaviour.Properties properties, int color) {
        super(UniformInt.of(1, 5), properties);
        dust = new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(color).toVector3f(), 1.0F);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    /** 左键开始挖掘时即点亮矿石 */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        activate(state, level, pos);
        super.attack(state, level, pos, player);
    }

    /** 小心行走的实体不会触发矿石 */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully()) {
            activate(state, level, pos);
        }
        super.stepOn(level, pos, state, entity);
    }

    /** 右键触发后，手里拿着可放置的方块时继续交给原版放置 */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        activate(state, level, pos);
        if (stack.getItem() instanceof BlockItem) {
            BlockPlaceContext placement = new BlockPlaceContext(player, hand, stack, hit);
            if (placement.canPlace()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    /** 只给已经亮起的矿石分配随机刻 */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(LIT);
    }

    /** 由世界的随机刻决定熄灭时间 */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.setBlockAndUpdate(pos, state.setValue(LIT, false));
        }
    }

    /** 亮起期间继续在露出的表面显示晶粒 */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            particles(level, pos, random);
        }
    }

    /** 让光照系统和存档都能识别点亮状态 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    /** 客户端立即显示粒子，发光状态由服务端统一同步 */
    private void activate(BlockState state, Level level, BlockPos pos) {
        particles(level, pos, level.getRandom());
        if (!level.isClientSide() && !state.getValue(LIT)) {
            level.setBlockAndUpdate(pos, state.setValue(LIT, true));
        }
    }

    /** 每个未被遮挡的面产生一粒粉末，位置比方块表面高一个像素 */
    private void particles(Level level, BlockPos pos, RandomSource random) {
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            if (!level.getBlockState(neighbor).isSolidRender(level, neighbor)) {
                double x = pos.getX() + coordinate(side.getStepX(), random);
                double y = pos.getY() + coordinate(side.getStepY(), random);
                double z = pos.getZ() + coordinate(side.getStepZ(), random);
                level.addParticle(dust, x, y, z, 0, 0, 0);
            }
        }
    }

    /** 垂直于表面的坐标固定，沿表面的两个坐标随机取值 */
    private double coordinate(int step, RandomSource random) {
        if (step == 0) {
            return random.nextFloat();
        }
        return 0.5 + step * PARTICLE_DISTANCE;
    }
}
