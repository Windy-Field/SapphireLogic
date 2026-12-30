package dev.sapphirelogic.resonance.tools.creature;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

/** 中立动物只追打刚伤害自己的对象，不主动找玩家或呼叫同伴 */
public abstract class WatchfulAnimal extends ValeAnimal {
    private static final int DEFENSE_TICKS = 100;
    private static final double CHASE_RADIUS = 10;

    /** 保留谷地动物的寻路和花纹同步 */
    protected WatchfulAnimal(EntityType<? extends WatchfulAnimal> type, Level level) {
        super(type, level);
    }

    /** 受击时优先自卫，放弃追赶后重新接受食物引导 */
    protected void watchfulGoals(Predicate<ItemStack> lure) {
        groundGoals(lure);
        targetSelector.addGoal(1, new Defense());
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, false));
    }

    /** 限制每一次追赶的时间和距离 */
    private final class Defense extends HurtByTargetGoal {
        private int until;

        /** 由原版受伤记录识别攻击者 */
        private Defense() {
            super(WatchfulAnimal.this);
        }

        /** 记录这一次自卫的结束时间 */
        @Override
        public void start() {
            until = tickCount + DEFENSE_TICKS;
            super.start();
        }

        /** 目标离开或时间到就停止，避免把中立动物一路引进村庄 */
        @Override
        public boolean canContinueToUse() {
            if (tickCount >= until || getTarget() == null || !closerThan(getTarget(), CHASE_RADIUS)) {
                return false;
            }
            return super.canContinueToUse();
        }
    }
}
