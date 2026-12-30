package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.GuardianEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

/** 巨像先上弦再敲钟，战败时铜扣松脱，最后一声钟响随摆锤落下 */
public final class ColossusEffects extends GuardianEffects {
    public static final ColossusEffects INSTANCE = new ColossusEffects();
    public static final int WIND = 12;
    public static final int STRIKE = 32;
    public static final int BREAK = 14;
    public static final int STOP = 38;

    /** 上弦两秒，停摆到消散共两秒八 */
    private ColossusEffects() {
        super(40, 56);
    }

    /** 地面的光向脚下收拢，锤子落下后再向场内扩散 */
    @Override
    public void entrance(ServerLevel level, Mob guardian, int tick) {
        if (tick < WIND && tick % 3 == 0) {
            ring(level, guardian, 0.18, 6.2 - tick * 0.25, CYAN);
        }
        if (tick == WIND) {
            guardian.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4F, 0.72F);
            sparks(level, guardian, guardian.getBbHeight() * 0.58, 1.2, 26);
        }
        if (tick == STRIKE) {
            guardian.playSound(SoundEvents.BELL_BLOCK, 1.5F, 0.8F);
        }
        if (tick >= STRIKE && tick % 2 == 0) {
            ring(level, guardian, 0.22, 3 + (tick - STRIKE) * 0.65, COPPER);
        }
    }

    /** 铜扣崩开后，冷光从胸腔向下退到地面 */
    @Override
    public void defeat(ServerLevel level, Mob guardian, int tick) {
        if (tick == 1) {
            guardian.playSound(SoundEvents.IRON_GOLEM_DEATH, 1.7F, 0.58F);
        }
        if (tick == BREAK) {
            guardian.playSound(SoundEvents.ANVIL_LAND, 0.78F, 0.62F);
            sparks(level, guardian, guardian.getBbHeight() * 0.54, 1.6, 56);
        }
        if (tick >= BREAK && tick < STOP && tick % 3 == 0) {
            double remaining = (double) (STOP - tick) / (STOP - BREAK);
            ring(level, guardian, remaining * 7, 3.1 + remaining, CYAN);
        }
        if (tick == STOP) {
            guardian.playSound(SoundEvents.BELL_BLOCK, 1.25F, 0.5F);
            sparks(level, guardian, 0.25, 2.4, 42);
        }
    }
}
