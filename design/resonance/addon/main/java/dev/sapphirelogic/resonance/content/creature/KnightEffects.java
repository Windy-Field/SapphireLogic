package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.GuardianEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

/** 铜甲骑士唤醒时先听见盾扣锁紧，战败后电流沿护甲向地面泄去 */
public final class KnightEffects extends GuardianEffects {
    public static final KnightEffects INSTANCE = new KnightEffects();
    public static final int BRACE = 10;
    public static final int READY = 25;
    public static final int DROP = 12;
    public static final int KNEEL = 30;

    /** 起身三十二刻，落盾和跪地共四十四刻 */
    private KnightEffects() {
        super(32, 44);
    }

    /** 脚边的电流爬到胸甲，先锁盾再把枪尖压向玩家 */
    @Override
    public void entrance(ServerLevel level, Mob guardian, int tick) {
        if (tick < BRACE && tick % 3 == 0) {
            ring(level, guardian, 0.18 + tick * 0.3, 1.8, CYAN);
        }
        if (tick == BRACE) {
            guardian.playSound(SoundEvents.SHIELD_BLOCK.value(), 1.2F, 0.7F);
            sparks(level, guardian, 3, 1.2, 22);
        }
        if (tick == READY) {
            guardian.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.3F, 0.65F);
            sparks(level, guardian, 4.2, 0.7, 14);
        }
    }

    /** 落盾的重响早于膝甲触地，最后一圈电流熄灭后只剩暗铜外壳 */
    @Override
    public void defeat(ServerLevel level, Mob guardian, int tick) {
        if (tick == DROP) {
            guardian.playSound(SoundEvents.SHIELD_BREAK.value(), 1.1F, 0.66F);
            ring(level, guardian, 0.22, 1.9, COPPER);
        }
        if (tick < KNEEL && tick % 4 == 0) {
            sparks(level, guardian, (KNEEL - tick) * 0.15, 0.88, 8);
        }
        if (tick == KNEEL) {
            guardian.playSound(SoundEvents.COPPER_BULB_TURN_OFF, 1.6F, 0.58F);
            ring(level, guardian, 0.17, 1.45, CYAN);
        }
    }
}
