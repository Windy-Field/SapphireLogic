package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 蓝晶灯决定放电方向，金色波纹贴地扩散，紫色光圈在原地收束 */
public final class ChimeAttack {
    private static final double WAVE_RADIUS = 21;
    private static final double WAVE_MARGIN = 0.2;
    private static final int WARNING_INTERVAL = 3;
    private static final double JUMP_HEIGHT = 0.58;
    private static final double STRIKE_RADIUS = 2.2;
    private static final float WAVE_DAMAGE = 7;
    private static final float STRIKE_DAMAGE = 11;
    private static final float ARC_DAMAGE = 9;
    private static final double LANE_WIDTH = 1.05;
    private static final double LANE_END = 13;
    private static final DustParticleOptions AMBER = new DustParticleOptions(0xFFAB37, 1.3F);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(0xBE79FF, 1.35F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(0x49F7FF, 1.2F);
    private final Mob source;
    private final Set<UUID> passed = new HashSet<>();
    private final TargetRotation rotation = new TargetRotation();
    private final List<Vec3> targets = new ArrayList<>();

    /** 每座守卫各自记录落点和已经越过波纹的玩家 */
    public ChimeAttack(Mob source) {
        this.source = source;
    }

    /** 第二拍落下后锁定第三拍的落点，玩家走开后光圈留在原地 */
    public void prepare(List<ServerPlayer> players) {
        passed.clear();
        targets.clear();
        for (ServerPlayer player : rotation.select(players)) {
            targets.add(player.position());
        }
    }

    /** 战斗重开时清掉之前的波纹、落点和选人顺序 */
    public void clear() {
        passed.clear();
        targets.clear();
        rotation.clear();
    }

    /** 青线、金环和紫圈分别提前一拍标出三种攻击。已存入电路的那一招不再预警 */
    public void warnPlayers(ServerLevel level, int elapsed, Clockwork.Phase phase, int slope) {
        if (elapsed % WARNING_INTERVAL != 0) {
            return;
        }
        if (phase == Clockwork.Phase.CIRCUIT) {
            drawLine(level, slope, false);
        } else if (phase == Clockwork.Phase.CHARGE) {
            circle(level, source.position(), 3.3, AMBER, 32);
        } else {
            for (Vec3 target : targets) {
                circle(level, target, STRIKE_RADIUS, VIOLET, 26);
                // 中心标记贴着地面，避免上升的药水粒子挡住第一人称视野
                level.sendParticles(VIOLET, target.x, target.y + 0.12, target.z, 3, 0.15, 0.02, 0.15, 0);
            }
        }
    }

    /** 放电只沿本轮两个亮台所在的对角线，石柱挡住的部分不造成伤害 */
    public void discharge(ServerLevel level, List<ServerPlayer> players, int slope) {
        drawLine(level, slope, true);
        source.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.35F);
        for (ServerPlayer player : players) {
            Vec3 offset = player.position().subtract(source.position());
            if (inLine(offset, slope) && clear(level, player)) {
                player.hurtServer(level, source.damageSources().mobAttack(source), ARC_DAMAGE);
            }
        }
    }

    /** 在两座对角灯之间划出与判定一致的放电轨迹 */
    private void drawLine(ServerLevel level, int direction, boolean fire) {
        int points = 36;
        if (fire) {
            points = 54;
        }
        for (int point = -points; point <= points; point = point + 1) {
            double step = point * LANE_END / points;
            double x = source.getX() + step;
            double z = source.getZ() + step * direction;
            double y = source.getY();
            level.sendParticles(CYAN, x, y + 0.22, z, 1, 0, 0, 0, 0);
            if (fire) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, 5, 0.22, 0.66, 0.22, 0.05);
            }
        }
    }

    /** 先求最近的线段位置，再检查玩家与这条线的水平距离 */
    private boolean inLine(Vec3 offset, int direction) {
        if (offset.y < -1 || offset.y > 2.5) {
            return false;
        }
        double along = (offset.x + direction * offset.z) / 2;
        double point = Math.clamp(along, -LANE_END, LANE_END);
        return Math.hypot(offset.x - point, offset.z - point * direction) <= LANE_WIDTH;
    }

    /** 波纹用一拍走完全场，检查两刻之间扫过的整段距离，半血加速后也不会漏判 */
    public void sweep(ServerLevel level, List<ServerPlayer> players, int elapsed, int period) {
        double step = WAVE_RADIUS / period;
        double inner = elapsed * step - WAVE_MARGIN;
        double radius = (elapsed + 1) * step;
        int count = Math.clamp((int) (radius * 5), 24, 88);
        circle(level, source.position(), radius, AMBER, count);
        for (ServerPlayer player : players) {
            Vec3 delta = player.position().subtract(source.position());
            double distance = delta.horizontalDistance();
            if (distance < inner || distance > radius + WAVE_MARGIN) {
                continue;
            }
            if (!passed.add(player.getUUID())) {
                continue;
            }
            if (delta.y >= -0.55 && delta.y < JUMP_HEIGHT && clear(level, player)) {
                player.hurtServer(level, source.damageSources().mobAttack(source), WAVE_DAMAGE);
            }
        }
    }

    /** 紫色标记只伤到仍站在光圈里的玩家，命中时不召唤闪电或破坏地面 */
    public void strike(ServerLevel level, List<ServerPlayer> players) {
        if (targets.isEmpty()) {
            return;
        }
        source.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.3F, 0.75F);
        for (Vec3 target : targets) {
            circle(level, target, STRIKE_RADIUS, VIOLET, 42);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.x, target.y + 0.4, target.z, 48, 0.8, 0.6, 0.8, 0.13);
        }
        // 先按玩家遍历，同一人踩到几个重叠的紫圈也只受一次落锤伤害
        for (ServerPlayer player : players) {
            if (inStrike(player) && clear(level, player)) {
                player.hurtServer(level, source.damageSources().mobAttack(source), STRIKE_DAMAGE);
            }
        }
        targets.clear();
    }

    /** 只在落锤时读取实际位置，锁定后可以横移离开危险区 */
    private boolean inStrike(ServerPlayer player) {
        for (Vec3 target : targets) {
            Vec3 delta = player.position().subtract(target);
            if (Math.abs(delta.y) <= 2 && delta.horizontalDistance() <= STRIKE_RADIUS) {
                return true;
            }
        }
        return false;
    }

    /** 空拍中让一簇蓝光从输出灯飞向摆锤，玩家能顺着光看清回击来自哪一台 */
    public void rebound(ServerLevel level, Vec3 lamp, int elapsed, int period) {
        Vec3 core = source.position().add(0, source.getBbHeight() * 0.5, 0);
        double progress = (elapsed + 1.0) / period;
        Vec3 point = lamp.lerp(core, progress);
        double height = point.y + Math.sin(progress * Math.PI) * 1.8;
        level.sendParticles(CYAN, point.x, height, point.z, 9, 0.14, 0.14, 0.14, 0.025);
        level.sendParticles(ParticleTypes.END_ROD, point.x, height, point.z, 3, 0.15, 0.13, 0.15, 0.025);
    }

    /** 回击抵达时短暂照亮铜扣和摆锤 */
    public void interrupt(ServerLevel level, Vec3 lamp) {
        Vec3 core = source.position().add(0, source.getBbHeight() * 0.5, 0);
        for (int step = 0; step <= 32; step = step + 1) {
            Vec3 point = lamp.lerp(core, step / 32.0);
            level.sendParticles(CYAN, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.END_ROD, core.x, core.y, core.z, 16, 0.45, 0.55, 0.45, 0.06);
    }

    /** 侧廊的石柱和玩家搭的墙都能挡住冲击 */
    private boolean clear(ServerLevel level, ServerPlayer player) {
        Vec3 from = source.position().add(0, 0.6, 0);
        Vec3 to = player.position().add(0, 0.6, 0);
        var sight = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source);
        return level.clip(sight).getType() == HitResult.Type.MISS;
    }

    /** 沿圆周均匀放置粒子，贴近地面并避开方块表面 */
    private void circle(ServerLevel level, Vec3 center, double radius, DustParticleOptions color, int count) {
        for (int index = 0; index < count; index = index + 1) {
            double angle = Math.TAU * index / count;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(color, x, center.y + 0.2, z, 1, 0, 0, 0, 0);
        }
    }
}
