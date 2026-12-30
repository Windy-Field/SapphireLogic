package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.ChainArc;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.ValeMonster;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/** 铜钟守卫近身抡锤，远处蓄电。两种攻击各有一段可闪避的预警 */
public final class RustWarden extends ValeMonster {
    private static final Family FAMILY = new Family("rust_warden", 0.91F, 1.79F, 1.43F);
    private static final int WINDUP = 12;
    private static final int COOLDOWN = 20;
    private static final int CHARGE = 22;
    private static final int RECHARGE = 120;
    private static final double MIN_DISTANCE = 4.0;
    private static final double MAX_DISTANCE = 12.0;
    private int nextArc = 55;

    /** 较慢的巡守者沿地面接近目标 */
    public RustWarden(EntityType<RustWarden> type, Level level) {
        super(type, level);
    }

    /** 钟锤伤害高于鸣晶蝠，但留出明显的准备时间 */
    public static void register() {
        FAMILY.monster(RustWarden::new, 24, 0.21, 5, Family::exposed);
    }

    /** 平时巡逻，靠近玩家后才准备落锤 */
    @Override
    protected void registerGoals() {
        var hammer = new ChargedStrike(WINDUP, COOLDOWN, SoundEvents.BELL_BLOCK, 0.62F);
        hunt(new NearestAttackableTargetGoal<>(this, Player.class, true), hammer);
        goalSelector.addGoal(1, new Discharge());
    }

    /** 两只锤臂积蓄电荷时保持原地，接近或退到掩体后都能中断放电 */
    private final class Discharge extends Goal {
        private LivingEntity locked;
        private int fireAt;

        /** 和近战追赶共用移动、视线控制，同一时刻只能执行一种 */
        private Discharge() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** 保留初次发现玩家时的反应时间 */
        @Override
        public boolean canUse() {
            return tickCount >= nextArc && !isBright() && reachable(getTarget());
        }

        /** 记录同一个目标，蓄力中途不切换 */
        @Override
        public void start() {
            locked = getTarget();
            fireAt = tickCount + CHARGE;
            nextArc = fireAt + RECHARGE;
            signal(true);
            getNavigation().stop();
            playSound(SoundEvents.COPPER_BULB_TURN_ON, 0.8F, 0.7F);
        }

        /** 目标丢失后取消本轮攻击 */
        @Override
        public boolean canContinueToUse() {
            return locked != null && getTarget() == locked && reachable(locked);
        }

        /** 每个游戏刻都更新一次预警 */
        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        /** 电火花从钟罩聚向前方，只在最后一刻判定命中 */
        @Override
        public void tick() {
            if (!reachable(locked) || !(level() instanceof ServerLevel server)) {
                return;
            }
            getLookControl().setLookAt(locked, 30, 30);
            if (tickCount >= fireAt) {
                ChainArc arc = new ChainArc(server, RustWarden.this);
                arc.release(locked);
                playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4F, 1.5F);
                stop();
            } else if (tickCount % 3 == 0) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getEyeY(), getZ(), 4, 0.44, 0.27, 0.44, 0.025);
            }
        }

        /** 不保留上一轮的目标 */
        @Override
        public void stop() {
            locked = null;
            signal(false);
        }

        /** 电弧不会隔墙蓄力，也不与近身攻击争用距离 */
        private boolean reachable(LivingEntity target) {
            if (target == null || !target.isAlive() || !canAttack(target)) {
                return false;
            }
            return !closerThan(target, MIN_DISTANCE) && closerThan(target, MAX_DISTANCE) && hasLineOfSight(target);
        }
    }
}
