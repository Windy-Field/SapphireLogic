package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.EchoPulse;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.ValeMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 鸣晶蝠沿用旧存档的注册名，改为在洞中悬飞，用有预警的回声攻击 */
public final class EchoProwler extends ValeMonster {
    private static final Family FAMILY = new Family("echo_prowler", 0.74F, 0.74F, 0.44F);
    private static final double CLOSE_RANGE = 3;
    private static final double RANGE = 12;
    private static final int WINDUP = 16;
    private static final int RECOVERY = 56;
    private int releaseAt;
    private int readyAt;
    private Vec3 aim;
    private Vec3 roost;
    private EchoPulse pulse;
    private LivingEntity locked;

    /** 原版实体碰撞照常处理，不让翅膀穿墙带动身体 */
    public EchoProwler(EntityType<EchoProwler> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** 近处仍能看见潜行玩家，远处会失去对脚步的追踪 */
    private boolean detects(LivingEntity target, ServerLevel level) {
        return !target.isShiftKeyDown() || closerThan(target, CLOSE_RANGE);
    }

    /** 沿用原版黑暗条件，洞中放置火把可阻止附近生成 */
    public static void register() {
        FAMILY.monster(EchoProwler::new, 14, 0.25, 3, Monster::checkMonsterSpawnRules);
    }

    /** 受击时优先自卫，平时寻找视线内的玩家 */
    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new Listen());
    }

    /** 服务端统一处理飞行、瞄准和声波，客户端只负责扇动翅膀 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!isNoGravity()) {
            setNoGravity(true);
        }
        if (pulse != null && !pulse.advance(level)) {
            pulse = null;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
            cancel();
            wander(level);
            return;
        }
        roost = null;
        lookAt(target, 25, 25);
        pursue(target);
        if (!closerThan(target, RANGE) || (locked != null && target != locked)) {
            cancel();
        } else if (aim == null && tickCount >= readyAt) {
            locked = target;
            aim = target.getBoundingBox().getCenter();
            releaseAt = tickCount + WINDUP;
            signal(true);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75F, 1.45F);
        } else if (aim != null && tickCount >= releaseAt) {
            pulse = new EchoPulse(this, target, aim);
            playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.45F, 1.5F);
            readyAt = tickCount + RECOVERY;
            cancel();
        }
    }

    /** 未发出的声波可以取消，已经飞出的声波仍沿原方向前进 */
    private void cancel() {
        locked = null;
        aim = null;
        signal(false);
    }

    /** 视野中没有猎物时，在附近空旷的几格之间短距离滑翔 */
    private void wander(ServerLevel level) {
        if (roost == null || horizontalCollision || verticalCollision || tickCount % 65 == 0) {
            BlockPos pos = blockPosition();
            for (int step = 0; step < 8; step = step + 1) {
                BlockPos spot = pos.offset(random.nextInt(9) - 4, random.nextInt(5) - 1, random.nextInt(9) - 4);
                if (level.isLoaded(spot) && level.isEmptyBlock(spot) && level.isEmptyBlock(spot.below())) {
                    roost = Vec3.atCenterOf(spot);
                    break;
                }
            }
        }
        if (roost == null) {
            fly(new Vec3(0, 0.06, 0));
            return;
        }
        Vec3 toward = roost.subtract(position());
        float yaw = (float) Math.toDegrees(Math.atan2(-toward.x, toward.z));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        fly(toward.normalize().scale(0.095));
    }

    /** 飞到约五格外的高度，蓄力期间悬停，玩家可以横向闪避 */
    private void pursue(LivingEntity target) {
        Vec3 offset = target.position().subtract(position());
        double distance = offset.horizontalDistance();
        double speed = 0;
        if (aim == null) {
            if (distance > 6) {
                speed = 0.17;
            } else if (distance < 4) {
                speed = -0.12;
            }
        }
        double rise = Math.clamp(target.getEyeY() + 0.35 - getY(), -0.12, 0.12);
        Vec3 direction = new Vec3(offset.x, 0, offset.z).normalize();
        fly(direction.scale(speed).add(0, rise, 0));
    }

    /** 飞行加速度有限，转弯时不突然换向 */
    private void fly(Vec3 velocity) {
        if (isInWater() || onGround()) {
            velocity = velocity.add(0, 0.15, 0);
        }
        setDeltaMovement(getDeltaMovement().lerp(velocity, 0.42));
        resetFallDistance();
    }

    /** 追踪期间也重新判断潜行状态 */
    private final class Listen extends NearestAttackableTargetGoal<Player> {
        /** 初次发现时检查视线和玩家模式 */
        private Listen() {
            super(EchoProwler.this, Player.class, true, EchoProwler.this::detects);
        }

        /** 脱离近身范围后可潜行脱战 */
        @Override
        public boolean canContinueToUse() {
            if (target == null || !detects(target, getServerLevel(mob))) {
                return false;
            }
            return super.canContinueToUse();
        }
    }
}
