package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.ValeMonster;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

/** 发条兵靠近后举起电叉。野外个体独自巡逻，钟庭召来的士兵只参加本场战斗 */
public final class ClockworkSoldier extends ValeMonster {
    public static final int WINDUP = 10;
    public static final int COOLDOWN = 26;
    private static final double HEALTH = 12;
    private static final double SPEED = 0.26;
    private static final double DAMAGE = 2;
    private static final int LOAD_GRACE = 40;
    private static final Family FAMILY = new Family("clockwork_soldier", 0.75F, 1.46F, 1.1F);
    private static EntityType<ClockworkSoldier> type;
    private UUID commander;
    private int missingTicks;

    /** 无指挥者的个体沿用普通怪物的自然消失规则 */
    public ClockworkSoldier(EntityType<ClockworkSoldier> kind, Level level) {
        super(kind, level);
    }

    /** 先露出发亮的电叉，刺中后再给发条留出回转时间 */
    @Override
    protected void registerGoals() {
        var fork = new ChargedStrike(WINDUP, COOLDOWN, SoundEvents.COPPER_BULB_TURN_ON, 1.65F);
        hunt(new NearestAttackableTargetGoal<>(this, Player.class, true), fork);
    }

    /** 电叉只造成一次触电，避免再叠加普通近战伤害和击退 */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!(target instanceof LivingEntity victim) || !canAttack(victim)) {
            return false;
        }
        if (!isWithinMeleeAttackRange(victim) || !hasLineOfSight(victim)) {
            return false;
        }
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean hit = WireShock.discharge(level, victim, damage);
        if (hit) {
            playSound(SoundEvents.COPPER_BULB_TURN_OFF, 0.85F, 1.45F);
        }
        return hit;
    }

    /** 发条兵不会误伤同伴或给铜甲骑士送去电击 */
    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof ClockworkSoldier || target instanceof ArenaGuardian || !super.canAttack(target)) {
            return false;
        }
        if (commander == null) {
            return true;
        }
        if (!(level() instanceof ServerLevel server) || !(target instanceof ServerPlayer player)) {
            return false;
        }
        if (server.getEntity(commander) instanceof PendulumColossus boss) {
            return boss.commands(this) && boss.fighting(player);
        }
        return false;
    }

    /** 用实际召唤者核对归属，只有本场的巨像才能在退场时收回它 */
    public boolean serves(PendulumColossus boss) {
        return boss.getUUID().equals(commander);
    }

    /** 野外和钟庭共用同一个实体类型，群系权重由物种清单决定 */
    public static void register() {
        type = FAMILY.monster(ClockworkSoldier::new, HEALTH, SPEED, DAMAGE, Family::exposed);
    }

    /** 只在已检查过的刻线上生成，先让电叉朝向钟盘中央 */
    static ClockworkSoldier summon(ServerLevel level, PendulumColossus boss, BlockPos pos) {
        ClockworkSoldier soldier = type.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (soldier == null) {
            return null;
        }
        soldier.commander = boss.getUUID();
        // 钟盘两端相隔超过野外怪物的索敌距离，只扩大这支队伍在场内的视野
        soldier.setHomeTo(boss.blockPosition(), PendulumColossus.RANGE);
        var sight = soldier.getAttribute(Attributes.FOLLOW_RANGE);
        sight.setBaseValue(PendulumColossus.RANGE * 2);
        soldier.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        double east = boss.getX() - soldier.getX();
        double south = boss.getZ() - soldier.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-east, south));
        soldier.setYRot(yaw);
        soldier.setYBodyRot(yaw);
        soldier.setYHeadRot(yaw);
        if (level.addFreshEntity(soldier)) {
            return soldier;
        }
        return null;
    }

    /** 跨区块读档时先等巨像载入，战斗已经结束的士兵不会留在下一场 */
    @Override
    public void tick() {
        if (commander != null && level() instanceof ServerLevel server) {
            if (server.getEntity(commander) instanceof PendulumColossus boss) {
                if (boss.binding().pending()) {
                    return;
                }
                if (!boss.commands(this)) {
                    discard();
                    return;
                }
                missingTicks = 0;
            } else {
                missingTicks = missingTicks + 1;
                if (missingTicks >= LOAD_GRACE) {
                    discard();
                    return;
                }
            }
        }
        super.tick();
    }

    /** 只有野外个体掉落铜粒，避免反复重置挑战刷取材料 */
    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return commander == null && super.shouldDropLoot(level);
    }

    /** 钟庭的经验奖励由巨像统一结算 */
    @Override
    public boolean shouldDropExperience() {
        return commander == null && super.shouldDropExperience();
    }

    /** 只记录召唤者的身份，未完成的攻击不跨存档继续 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("ClockCommander", UUIDUtil.CODEC, commander);
    }

    /** 没有召唤者的野外个体读档后仍能独自活动 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        commander = input.read("ClockCommander", UUIDUtil.CODEC).orElse(null);
    }
}
