package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Flight;
import dev.sapphirelogic.resonance.tools.creature.ValeMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/** 掠风隼只在露天的夜间高地生成，展翼示警后沿锁定的方向俯冲 */
public final class GaleKite extends ValeMonster {
    private static final Family FAMILY = new Family("gale_kite", 0.88F, 0.82F, 0.59F);
    private static final int WARNING = 22;
    private static final int DIVE_LIMIT = 26;
    private static final int REST = 74;
    private static final double DIVE_SPEED = 0.72;
    private static final double RANGE = 11;
    private static final double MIN_HEIGHT = 2.3;
    private static final double ORBIT_RADIUS = 5;
    private static final double ORBIT_HEIGHT = 4;
    private final Flight flight = new Flight(this, 0.19);
    private int nextAttack;
    private int launchAt;
    private Vec3 aim;
    private LivingEntity locked;

    /** 原版碰撞箱约束飞行，俯冲不会穿过墙壁 */
    public GaleKite(EntityType<GaleKite> type, Level level) {
        super(type, level);
    }

    /** 沿用原版怪物的光照、难度和消失规则 */
    public static void register() {
        FAMILY.monster(GaleKite::new, 14, 0.21, 4, GaleKite::canHunt);
    }

    /** 只在看得见天空的高处检查怪物出生条件 */
    private static boolean canHunt(EntityType<GaleKite> type, ServerLevelAccessor level,
                                   EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.canSeeSky(pos) && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    /** 目标选择由原版负责，创造和旁观玩家不受攻击 */
    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 先拉开高度，再示警、俯冲和回升。锁定后横移能躲开 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (aim != null) {
            dive(level);
            return;
        }
        var target = getTarget();
        if (!visibleTarget(level, target)) {
            flight.wander(level, 5);
            return;
        }
        if (tickCount < nextAttack || !closerThan(target, RANGE) || getY() < target.getY() + MIN_HEIGHT) {
            circle(target);
            return;
        }
        // 队友接近或反击可能改变原版目标，已经预警的俯冲只属于原来的那一个
        locked = target;
        aim = target.getBoundingBox().getCenter();
        launchAt = tickCount + WARNING;
        signal(true);
        playSound(SoundEvents.PHANTOM_FLAP, 0.76F, 1.5F);
    }

    /** 按游戏刻绕目标盘旋，避免一旦进入攻击范围就贴住玩家 */
    private void circle(LivingEntity target) {
        double angle = (tickCount + getId()) * 0.035;
        double east = Math.cos(angle) * ORBIT_RADIUS;
        double south = Math.sin(angle) * ORBIT_RADIUS;
        Vec3 perch = target.position().add(east, ORBIT_HEIGHT, south);
        flight.approach(perch, 0.26);
    }

    /** 只在接触时结算一次伤害，错过原落点或视线被遮住就收招 */
    private void dive(ServerLevel level) {
        var target = getTarget();
        if (target != locked || !visibleTarget(level, target)) {
            recover();
            return;
        }
        Vec3 delta = aim.subtract(position());
        flight.face(delta);
        if (tickCount < launchAt) {
            flight.steer(Vec3.ZERO);
            if (tickCount % 5 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 2, 0.25, 0.08, 0.25, 0.015);
            }
            return;
        }
        if (tickCount == launchAt) {
            playSound(SoundEvents.PHANTOM_SWOOP, 0.7F, 1.45F);
        }
        if (getBoundingBox().inflate(0.45).intersects(target.getBoundingBox())) {
            if (doHurtTarget(level, target)) {
                float force = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
                var hit = damageSources().mobAttack(this);
                target.knockback(0.48, getX() - target.getX(), getZ() - target.getZ(), hit, force);
                level.sendParticles(ParticleTypes.SMALL_GUST, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            }
            recover();
        } else if (delta.lengthSqr() < 0.4 || horizontalCollision || verticalCollision || tickCount >= launchAt + DIVE_LIMIT) {
            recover();
        } else {
            flight.steer(delta.normalize().scale(DIVE_SPEED));
        }
    }

    /** 预警和命中都要检查目标，玩家换维度或切换模式后立即停止追击 */
    private boolean visibleTarget(ServerLevel level, LivingEntity target) {
        if (target == null || target.level() != level || !target.isAlive()) {
            return false;
        }
        return canAttack(target) && hasLineOfSight(target);
    }

    /** 让玩家看清结束时机，也给隼留下重新爬升的时间 */
    private void recover() {
        signal(false);
        aim = null;
        locked = null;
        nextAttack = tickCount + REST;
        flight.steer(new Vec3(0, 0.42, 0));
    }
}
