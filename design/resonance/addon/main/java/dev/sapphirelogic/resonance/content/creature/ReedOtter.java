package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.WatchfulAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumSet;

/** 苇尾獭只在水边收鱼，回赠它从浅滩翻出来的小物件 */
public final class ReedOtter extends WatchfulAnimal {
    private static final Family FAMILY = new Family("reed_otter", 0.72F, 0.68F, 0.49F);
    private static final int SEARCH_TICKS = 30;
    private static final int REST_TICKS = 2400;
    private static final int BANK_RADIUS = 3;
    private static final int CHECK_INTERVAL = 20;
    private long nextMeal;
    private int searching;

    /** 新来的水獭可以立即收鱼 */
    public ReedOtter(EntityType<ReedOtter> type, Level level) {
        super(type, level);
    }

    /** 在浅滩岸边出现，避免生成在深水或干旱的石坡上 */
    private static boolean shore(EntityType<ReedOtter> type, ServerLevelAccessor level,
                                 EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!EntitySpawnReason.ignoresLightRequirements(reason) && level.getRawBrightness(pos, 0) <= 8) {
            return false;
        }
        var ground = level.getBlockState(pos.below());
        if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.SAND) && !ground.is(Blocks.GRAVEL)) {
            return false;
        }
        return waterNear(level, pos, 4);
    }

    /** 玩家可以手持生鳕鱼或生鲑鱼引路 */
    private static boolean likes(ItemStack stack) {
        return stack.is(Items.COD) || stack.is(Items.SALMON);
    }

    /** 水边才会收鱼，休息中、打斗中或离水太远时都不消耗物品 */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack food = player.getItemInHand(hand);
        if (!likes(food) || getTarget() != null || searching > 0 || level().getGameTime() < nextMeal) {
            return super.mobInteract(player, hand);
        }
        if (!waterNear(level(), blockPosition(), 2)) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            food.consume(1, player);
            heal(3);
            searching = SEARCH_TICKS;
            nextMeal = level().getGameTime() + REST_TICKS;
            setBright(true);
            playSound(SoundEvents.GENERIC_EAT.value(), 0.55F, 1.35F);
        }
        return InteractionResult.SUCCESS;
    }

    /** 登记水边落点和受击时的反击伤害 */
    public static void register() {
        FAMILY.animal(ReedOtter::new, 12, 0.26, 2, ReedOtter::shore);
    }

    /** 共享游水、受伤反击和跟随行为 */
    @Override
    protected void registerGoals() {
        watchfulGoals(ReedOtter::likes);
        goalSelector.addGoal(3, new ReturnToBank());
    }

    /** 搜寻片刻后只交付一次，偶尔能找到海晶碎片 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount <= 2 || (tickCount + getId()) % CHECK_INTERVAL == 0) {
            rememberBank();
        }
        if (searching <= 0) {
            return;
        }
        searching = searching - 1;
        if (searching == 0) {
            setBright(false);
            if (random.nextInt(5) == 0) {
                spawnAtLocation(level, Items.PRISMARINE_SHARD);
            } else {
                spawnAtLocation(level, new ItemStack(Items.CLAY_BALL, 2));
            }
            playSound(SoundEvents.GENERIC_SPLASH, 0.4F, 1.25F);
        }
    }

    /** 记下可以站稳的河岸。跟随玩家到另一片水边后可以安家 */
    private void rememberBank() {
        if (onGround() && waterNear(level(), blockPosition(), 2)) {
            setHomeTo(blockPosition(), BANK_RADIUS);
        }
    }

    /** 存档后继续等待，避免反复读档跳过休息 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("NextMeal", nextMeal);
        output.putInt("Searching", searching);
    }

    /** 只恢复尚未完成的那一次搜寻 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        nextMeal = input.getLongOr("NextMeal", 0);
        searching = input.getIntOr("Searching", 0);
        setBright(searching > 0);
    }

    /** 自卫和跟随优先。闲逛走远以后，回到上次见到水的地方 */
    private final class ReturnToBank extends Goal {
        private int retry;

        /** 只占用移动控制，不影响转头 */
        private ReturnToBank() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        /** 避免在断路时每刻重复寻路，也不主动加载远处区块 */
        @Override
        public boolean canUse() {
            if (!hasHome() || isWithinHome() || tickCount < retry) {
                return false;
            }
            return level().isLoaded(getHomePosition());
        }

        /** 朝河边那格的中心移动，停在离水两格内就能喂鱼 */
        @Override
        public void start() {
            retry = tickCount + CHECK_INTERVAL;
            BlockPos bank = getHomePosition();
            getNavigation().moveTo(bank.getX() + 0.5, bank.getY(), bank.getZ() + 0.5, 1.05);
        }

        /** 回到岸边或无法到达时，恢复原有活动 */
        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && !isWithinHome();
        }
    }

    /** 查脚下到低一格的水面，不把隔层的地下水当作河岸 */
    private static boolean waterNear(LevelReader level, BlockPos pos, int radius) {
        ChunkPos generating = null;
        if (level instanceof WorldGenRegion region) {
            generating = region.getCenter();
        }
        for (int east = -radius; east <= radius; east = east + 1) {
            for (int south = -radius; south <= radius; south = south + 1) {
                BlockPos point = pos.offset(east, 0, south);
                // 生成群落时只看当前区块，玩家喂食时允许检查已加载的河道
                if (generating != null && !generating.equals(ChunkPos.containing(point))) {
                    continue;
                }
                if (level instanceof Level loaded && !loaded.isLoaded(point)) {
                    continue;
                }
                if (level.isWaterAt(point) || level.isWaterAt(point.below())) {
                    return true;
                }
            }
        }
        return false;
    }
}
