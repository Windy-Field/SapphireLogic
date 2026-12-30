package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.WatchfulAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;

/** 铃角羊用颈铃提醒同行的人，敌人离开后才会再次报警 */
public final class ChimeRam extends WatchfulAnimal {
    private static final Family FAMILY = new Family("chime_ram", 0.93F, 1.31F, 1.08F);
    private static final int WATCH_INTERVAL = 20;
    private static final int QUIET_TICKS = 160;
    private int ringAfter;

    /** 颈铃平时保持暗色 */
    public ChimeRam(EntityType<ChimeRam> type, Level level) {
        super(type, level);
    }

    /** 山坡上长草的地面和裸岩都能落脚 */
    private static boolean hillside(EntityType<ChimeRam> type, ServerLevelAccessor level,
                                    EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!EntitySpawnReason.ignoresLightRequirements(reason) && level.getRawBrightness(pos, 0) <= 8) {
            return false;
        }
        var ground = level.getBlockState(pos.below());
        return ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.STONE) || ground.is(Blocks.MOSS_BLOCK);
    }

    /** 可用小麦把羊引到岗哨边 */
    private static boolean likes(ItemStack stack) {
        return stack.is(Items.WHEAT);
    }

    /** 登记生命、移动速度和顶撞伤害 */
    public static void register() {
        FAMILY.animal(ChimeRam::new, 16, 0.23, 3, ChimeRam::hillside);
    }

    /** 平时吃草游荡，只有受伤才顶撞攻击者 */
    @Override
    protected void registerGoals() {
        watchfulGoals(ChimeRam::likes);
    }

    /** 每秒扫视一次，错开不同羊的检查时刻 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if ((tickCount + getId()) % WATCH_INTERVAL != 0) {
            return;
        }
        boolean danger = seesMonster(level);
        if (danger && !isBright() && tickCount >= ringAfter) {
            playSound(SoundEvents.BELL_BLOCK, 0.46F, 1.6F);
            ringAfter = tickCount + QUIET_TICKS;
        }
        setBright(danger);
    }

    /** 只提醒视野内的活怪物，墙后和地下的目标不算 */
    private boolean seesMonster(ServerLevel level) {
        var range = getBoundingBox().inflate(10, 5, 10);
        for (Monster threat : level.getEntitiesOfClass(Monster.class, range)) {
            if (threat.isAlive() && hasLineOfSight(threat)) {
                return true;
            }
        }
        return false;
    }
}
