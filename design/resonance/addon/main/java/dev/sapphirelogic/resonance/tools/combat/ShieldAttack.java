package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.tools.wire.WireCover;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 铜甲骑士先固定冲锋落点，再沿直线冲刺，停稳后在身边砸盾 */
public final class ShieldAttack {
    public static final double RUSH_SPEED = 0.78;
    private static final double ARRIVAL = 0.15;
    static final double RUSH_REACH = 1.76;
    private static final double MARK_HEIGHT = WireCover.HEIGHT + 0.08;
    public static final double SLAM_REACH = 4.2;
    private static final float RUSH_DAMAGE = 14;
    private static final float SLAM_DAMAGE = 16;
    private static final DustParticleOptions TRAIL = new DustParticleOptions(0xFF7736, 1.35F);
    private static final DustParticleOptions RING = new DustParticleOptions(0xF13324, 1.5F);
    private final Mob source;
    private final Set<UUID> struck = new HashSet<>();
    private Vec3 destination;
    private Vec3 lastStep;

    /** 保存本场冲锋已经撞到的玩家 */
    public ShieldAttack(Mob source) {
        this.source = source;
    }

    /** 落点由蓄力开始那一刻决定，玩家横移后不会被追着转弯 */
    public void aim(Vec3 point) {
        destination = point;
        lastStep = null;
        struck.clear();
    }

    /** 用橙色标出实际冲锋路径 */
    public void preview(ServerLevel level) {
        for (int index = 1; index <= 30; index = index + 1) {
            Vec3 point = source.position().lerp(destination, index / 30.0);
            level.sendParticles(TRAIL, point.x, point.y + MARK_HEIGHT, point.z, 1, 0, 0, 0, 0);
        }
    }

    /** 利用原版实体移动和方块碰撞，停在预定落点或挡住冲锋的墙前 */
    public boolean rush(ServerLevel level, List<ServerPlayer> players) {
        impact(level, players, RUSH_REACH, RUSH_DAMAGE);
        Vec3 remaining = destination.subtract(source.position());
        double distance = remaining.horizontalDistance();
        // 起步前的碰撞标记可能来自上一段侧移，只有实际迈出第一步后才能判断这次是否撞停
        if (distance < ARRIVAL || blocked()) {
            source.setDeltaMovement(Vec3.ZERO);
            return true;
        }
        lastStep = source.position();
        double step = Math.min(distance, RUSH_SPEED) / distance;
        // 只控制冲锋的水平方向，离开盖板时仍能靠重力落回裸线
        source.setDeltaMovement(remaining.x * step, source.getDeltaMovement().y, remaining.z * step);
        return false;
    }

    /** 区分按计划跑完和提前撞停，避免每次正常冲锋都找路 */
    public boolean stoppedShort() {
        return destination.subtract(source.position()).horizontalDistance() >= ARRIVAL;
    }

    /** 斜撞可能沿墙滑动，正撞则可能完全没有位移，两种情况都先停下来 */
    private boolean blocked() {
        if (lastStep == null) {
            return false;
        }
        return source.horizontalCollision || lastStep.subtract(source.position()).horizontalDistance() < ARRIVAL;
    }

    /** 在盾击前显示红圈，圈外和石柱后方均可躲避 */
    public void warnSlam(ServerLevel level) {
        for (int index = 0; index < 42; index = index + 1) {
            double angle = index * Math.TAU / 42;
            double x = source.getX() + SLAM_REACH * Math.cos(angle);
            double z = source.getZ() + SLAM_REACH * Math.sin(angle);
            level.sendParticles(RING, x, source.getY() + MARK_HEIGHT, z, 1, 0, 0, 0, 0);
        }
    }

    /** 盾击只伤害范围内的玩家，地线和盖板保持原状 */
    public void slam(ServerLevel level, List<ServerPlayer> players) {
        struck.clear();
        impact(level, players, SLAM_REACH, SLAM_DAMAGE);
        source.playSound(SoundEvents.ANVIL_LAND, 0.8F, 0.65F);
        level.sendParticles(ParticleTypes.CRIT, source.getX(), source.getY() + 0.3, source.getZ(),
                55, 1.7, 0.15, 1.7, 0.18);
    }

    /** 同一段冲锋只撞一次，不会隔墙或跨楼层命中 */
    private void impact(ServerLevel level, List<ServerPlayer> players, double reach, float amount) {
        for (ServerPlayer player : players) {
            Vec3 offset = player.position().subtract(source.position());
            if (offset.horizontalDistance() > reach || Math.abs(offset.y) > 2.5) {
                continue;
            }
            if (source.hasLineOfSight(player) && struck.add(player.getUUID())) {
                player.hurtServer(level, source.damageSources().mobAttack(source), amount);
            }
        }
    }
}
