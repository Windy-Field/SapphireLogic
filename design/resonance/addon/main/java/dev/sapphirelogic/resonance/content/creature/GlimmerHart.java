package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.ValeAnimal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 晶角鹿用鹿角显示脚下附近的蓝晶线是否带电 */
public final class GlimmerHart extends ValeAnimal {
    private static final int RANGE = 3;
    private static final int CHECK_INTERVAL = 8;
    private static final Family FAMILY = new Family("glimmer_hart", 0.92F, 1.8F, 1.57F);

    /** 创建一头未感应到蓝晶信号的鹿 */
    public GlimmerHart(EntityType<GlimmerHart> type, Level level) {
        super(type, level);
    }

    /** 鹿喜欢紫水晶碎片，拿在手里即可带路 */
    private static boolean likes(ItemStack stack) {
        return stack.is(Items.AMETHYST_SHARD);
    }

    /** 按物种登记碰撞箱、生命值和行走速度 */
    public static void register() {
        FAMILY.register(GlimmerHart::new, 18.0, 0.25);
    }

    /** 添加陆地寻路与跟随目标 */
    @Override
    protected void registerGoals() {
        groundGoals(GlimmerHart::likes);
    }

    /** 将每头鹿的检测时间错开，只在第一次亮起时发出轻响 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if ((tickCount + getId()) % CHECK_INTERVAL != 0) {
            return;
        }
        boolean active = sensesWire(level);
        if (active && !isBright()) {
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, 1.4F);
        }
        setBright(active);
    }

    /** 只读已加载的蓝晶粉，不读取红石信号，也不向外供电 */
    private boolean sensesWire(ServerLevel level) {
        BlockPos feet = blockPosition();
        BlockPos low = feet.offset(-RANGE, -1, -RANGE);
        BlockPos high = feet.offset(RANGE, 1, RANGE);
        for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState block = level.getBlockState(pos);
            if (block.getBlock() instanceof SapphireWireBlock && block.getValue(BlockStateProperties.POWERED)) {
                return true;
            }
        }
        return false;
    }
}
