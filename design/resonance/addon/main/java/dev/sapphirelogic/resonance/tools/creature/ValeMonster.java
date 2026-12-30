package dev.sapphirelogic.resonance.tools.creature;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 野外敌对生物沿用原版的难度、消失和攻击规则 */
public abstract class ValeMonster extends Monster implements Markings {
    private static final EntityDataAccessor<Boolean> ALERT =
            SynchedEntityData.defineId(ValeMonster.class, EntityDataSerializers.BOOLEAN);

    /** 让原版处理光照、受伤和距离过远时的移除 */
    protected ValeMonster(EntityType<? extends ValeMonster> type, Level level) {
        super(type, level);
    }

    /** 物种只需提供发现猎物和近身攻击的方式 */
    protected void hunt(NearestAttackableTargetGoal<Player> selection, MeleeAttackGoal attack) {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, attack);
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, selection);
    }

    /** 生成时先熄灭警示花纹 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ALERT, false);
    }

    /** 动作与体色使用相同的服务端状态 */
    @Override
    public boolean isBright() {
        return entityData.get(ALERT);
    }

    /** 只同步警戒状态，不在客户端搜索玩家 */
    protected void signal(boolean alert) {
        entityData.set(ALERT, alert);
    }

    /** 铜钟守卫和发条兵举起武器后先停步，给玩家留下退开或寻找掩体的时间 */
    protected final class ChargedStrike extends MeleeAttackGoal {
        private final int windup;
        private final SoundEvent warning;
        private final float pitch;
        private LivingEntity locked;
        private int impact;

        /** 蓄力和冷却都以游戏刻计，命中后由各自的生物决定伤害类型 */
        public ChargedStrike(int windup, int cooldown, SoundEvent warning, float pitch) {
            super(ValeMonster.this, 1.0, true, cooldown);
            this.windup = windup;
            this.warning = warning;
            this.pitch = pitch;
        }

        /** 起手和命中各检查一次攻击距离，已举起的武器不会突然转向另一个人 */
        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (locked == null) {
                if (canPerformAttack(target)) {
                    locked = target;
                    impact = tickCount + windup;
                    signal(true);
                    getNavigation().stop();
                    playSound(warning, 0.62F, pitch);
                }
                return;
            }
            getNavigation().stop();
            if (tickCount >= impact) {
                signal(false);
                if (locked == target && canPerformAttack(target)) {
                    super.checkAndPerformAttack(target);
                } else {
                    resetAttackCooldown();
                }
                locked = null;
            }
        }

        /** 失去目标后放下武器，下一次接近时重新预警 */
        @Override
        public void stop() {
            locked = null;
            signal(false);
            super.stop();
        }
    }
}
