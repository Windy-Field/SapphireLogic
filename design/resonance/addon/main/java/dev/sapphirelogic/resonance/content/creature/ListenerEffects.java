package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.GuardianEffects;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** 发报锤、红眼和肩部火星使用同一套摩斯节拍 */
final class ListenerEffects extends GuardianEffects {
    private static final int LAST_TAPS = 19;
    static final int LAST_SIGNAL = LAST_TAPS * StationSignal.SOS_UNIT;
    static final ListenerEffects INSTANCE = new ListenerEffects();
    private static final DustParticleOptions EMBERS = new DustParticleOptions(0xFF1927, 1.8F);
    private static final DustParticleOptions HOT = new DustParticleOptions(0xFF581A, 1.25F);

    /** 起身留两秒，停机时在最后两点之前中断求救 */
    private ListenerEffects() {
        super(40, LAST_SIGNAL + 12);
    }

    /** 先抬起两只收音盘，再点亮报务机 */
    @Override
    public void entrance(ServerLevel level, Mob guardian, int tick) {
        if (tick == 1) {
            guardian.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.2F, 0.65F);
        }
        if (tick == 24) {
            sparks(level, guardian, 2.35, 0.55, 14);
        }
    }

    /** 每个点划开始时敲一次铜锤，长划中间每半拍保持一次晶体共鸣 */
    void telegraph(Mob guardian, StationSignal signal, int tick) {
        int duration = signal.unitTicks();
        int beat = tick / duration;
        if (!signal.lit(beat) || tick % (duration / 2) != 0) {
            return;
        }
        if (tick % duration == 0 && !signal.lit(beat - 1)) {
            guardian.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.05F, 1.18F);
        }
        guardian.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.75F, 1.25F);
    }

    /** 破甲先传出断裂声，随后在左右肩缝持续冒出火星，亮拍喷出更亮的一股 */
    void overload(ServerLevel level, Listener machine, int age) {
        int tick = age % StationSignal.SOS.cycle();
        if (age > 0) {
            telegraph(machine, StationSignal.SOS, tick);
        }
        if (age == 1 || age == 18) {
            machine.playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.8F, 0.66F);
            sparks(level, machine, 4.7, 2.2, 34);
        }
        if (age % 3 != 0) {
            return;
        }
        boolean lit = StationSignal.SOS.lit(tick / StationSignal.SOS_UNIT);
        double yaw = Math.toRadians(machine.getYRot());
        Vec3 across = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 center = machine.position().add(0, 4.8, 0);
        for (int side : new int[]{-1, 1}) {
            Vec3 vent = center.add(across.scale(side * 2.48)).add(forward.scale(0.56));
            level.sendParticles(EMBERS, vent.x, vent.y, vent.z, 6, 0.38, 0.75, 0.53, 0.05);
            if (lit) {
                level.sendParticles(HOT, vent.x, vent.y + 0.6, vent.z, 5, 0.28, 0.35, 0.44, 0.08);
            }
            if (age % 9 == 0) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, vent.x, vent.y + 0.6, vent.z,
                        1, 0.13, 0.1, 0.13, 0.017);
            }
        }
        if (lit) {
            Vec3 spark = center.add(forward.scale(2.5));
            level.sendParticles(EMBERS, spark.x, spark.y, spark.z, 5, 1.15, 0.8, 0.36, 0.1);
        }
    }

    /** 急促的求救在最后两点之前中断，不改变场地和报台 */
    @Override
    public void defeat(ServerLevel level, Mob guardian, int tick) {
        if (tick <= LAST_SIGNAL) {
            telegraph(guardian, StationSignal.SOS, tick - 1);
        }
        if (tick == LAST_SIGNAL) {
            guardian.playSound(SoundEvents.ANVIL_LAND, 0.85F, 0.53F);
            sparks(level, guardian, 0.8, 0.9, 18);
        }
    }
}
