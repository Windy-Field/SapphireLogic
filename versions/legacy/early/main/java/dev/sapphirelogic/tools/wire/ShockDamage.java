package dev.sapphirelogic.tools.wire;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** 旧版没有伤害类型注册表，由同一个伤害来源对象标识蓝晶电击 */
final class ShockDamage extends DamageSource {
    private static final ShockDamage SHOCK = new ShockDamage();

    /** 旧版把抗性和保护附魔一起放在魔法减伤里结算，所以两类减伤都要跳过 */
    private ShockDamage() {
        super("sapphirelogic.shock");
        bypassArmor();
        bypassMagic();
    }

    /** 旧版在实体上直接结算伤害 */
    static boolean hurt(ServerLevel level, LivingEntity victim, float amount) {
        return victim.hurt(SHOCK, amount);
    }

    /** 其他魔法或闪电伤害不能代替蓝晶电击 */
    static boolean matches(DamageSource source) {
        return source == SHOCK;
    }
}
