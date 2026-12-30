package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 每刻沿原方向前进一小段，锁定后玩家可以侧移或躲到掩体后 */
public final class EchoPulse {
    private static final double SPEED = 0.72;
    private static final int LIFETIME = 21;
    private static final DustParticleOptions TRAIL = new DustParticleOptions(0xA78BFA, 1.1F);
    private final Mob source;
    private final LivingEntity target;
    private final Vec3 step;
    private Vec3 position;
    private int age;

    /** 朝预警时记下的位置发射，出手后不再追踪 */
    public EchoPulse(Mob source, LivingEntity target, Vec3 aim) {
        this.source = source;
        this.target = target;
        position = source.getEyePosition();
        step = aim.subtract(position).normalize().scale(SPEED);
    }

    /** 返回真表示声波仍在飞行。先检测墙面，再判断本段是否碰到目标 */
    public boolean advance(ServerLevel level) {
        if (age >= LIFETIME || !target.isAlive() || level != target.level() || !source.canAttack(target)) {
            return false;
        }
        Vec3 end = position.add(step);
        if (!level.isLoaded(BlockPos.containing(end))) {
            return false;
        }
        var wall = level.clip(new ClipContext(position, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
        Vec3 stop = wall.getLocation();
        var body = target.getBoundingBox().inflate(0.13);
        if (body.contains(position) || body.clip(position, stop).isPresent()) {
            target.hurtServer(level, source.damageSources().indirectMagic(source, source), 3);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, stop.x, stop.y, stop.z, 6, 0.14, 0.16, 0.14, 0.02);
            return false;
        }
        if (wall.getType() != HitResult.Type.MISS) {
            return false;
        }
        position = end;
        age = age + 1;
        level.sendParticles(TRAIL, end.x, end.y, end.z, 4, 0.1, 0.1, 0.1, 0.0);
        level.sendParticles(ParticleTypes.GLOW, end.x, end.y, end.z, 1, 0, 0, 0, 0.005);
        return true;
    }
}
