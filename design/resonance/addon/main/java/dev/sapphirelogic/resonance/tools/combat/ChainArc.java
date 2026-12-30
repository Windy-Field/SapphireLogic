package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** 逐段检查可见性和距离，电弧只击中玩家和敌对生物，不改变方块 */
public final class ChainArc {
    private static final int[] DAMAGE = {4, 3, 2};
    private static final double FIRST_RANGE = 12;
    private static final double HOP = 4.5;
    private static final DustParticleOptions BLUE = new DustParticleOptions(0x58CCFF, 0.92F);
    private final ServerLevel level;
    private final Mob source;
    private final Set<LivingEntity> visited = new HashSet<>();

    /** 一次放电独占自己的命中记录 */
    public ChainArc(ServerLevel level, Mob source) {
        this.level = level;
        this.source = source;
    }

    /** 最多命中三次。第一次被遮挡时不会改打墙后的其他目标 */
    public int release(LivingEntity first) {
        LivingEntity from = source;
        LivingEntity victim = first;
        for (int index = 0; index < DAMAGE.length; index = index + 1) {
            if (victim == null || !eligible(victim)) {
                break;
            }
            if (index == 0 && (!from.closerThan(victim, FIRST_RANGE) || !clear(from, victim))) {
                break;
            }
            draw(from.getEyePosition(), victim.getEyePosition());
            boolean hit = victim.hurtServer(level, source.damageSources().indirectMagic(source, source), DAMAGE[index]);
            if (!hit) {
                break;
            }
            visited.add(victim);
            from = victim;
            if (index + 1 < DAMAGE.length) {
                victim = nearest(from);
            }
        }
        return visited.size();
    }

    /** 同一目标不重复命中，跳过村民、宠物、同类、队友和无敌玩家 */
    public boolean eligible(LivingEntity victim) {
        if (victim.getType() == source.getType() || victim.level() != level || !victim.isAlive()) {
            return false;
        }
        if (victim instanceof Player player) {
            if (player.isCreative() || player.isSpectator()) {
                return false;
            }
        } else if (!(victim instanceof Enemy)) {
            return false;
        }
        return !visited.contains(victim) && !source.isAlliedTo(victim) && source.canAttack(victim);
    }

    /** 只在上一个命中点附近选最近的可见目标 */
    private LivingEntity nearest(LivingEntity from) {
        LivingEntity next = null;
        double distance = HOP * HOP;
        var area = from.getBoundingBox().inflate(HOP);
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, area)) {
            double squared = from.distanceToSqr(candidate);
            if (squared <= distance && eligible(candidate) && clear(from, candidate)) {
                next = candidate;
                distance = squared;
            }
        }
        return next;
    }

    /** 每次跳转都重新做方块碰撞检测 */
    private boolean clear(LivingEntity from, LivingEntity to) {
        var ray = new ClipContext(from.getEyePosition(), to.getEyePosition(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, from);
        return level.clip(ray).getType() == HitResult.Type.MISS;
    }

    /** 用短折线和少量原版电火花画出路径，不生成会引火的闪电实体 */
    private void draw(Vec3 start, Vec3 end) {
        int points = (int) Math.ceil(start.distanceTo(end) * 3);
        for (int index = 0; index < points; index = index + 1) {
            Vec3 point = start.lerp(end, (double) index / points);
            double offset = 0.08;
            if (index % 2 == 0) {
                offset = -offset;
            }
            level.sendParticles(BLUE, point.x, point.y + offset, point.z, 1, 0, 0, 0, 0);
            if (index % 4 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 2, 0.07, 0.12, 0.07, 0.08);
            }
        }
    }
}
