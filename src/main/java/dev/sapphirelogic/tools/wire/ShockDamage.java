package dev.sapphirelogic.tools.wire;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/** 由每个世界自己的伤害类型注册表创建电击，避免混同闪电、药水和其他模组的攻击 */
final class ShockDamage {
    private static final ResourceKey<DamageType> SHOCK =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.tryParse("sapphirelogic:shock"));

    /** 金属增伤已在接触时算好，伤害类型标签让护甲、附魔和抗性不再削减这次伤害 */
    static boolean hurt(ServerLevel level, LivingEntity victim, float amount) {
        return victim.hurtServer(level, level.damageSources().source(SHOCK), amount);
    }

    /** 判断来源是否为蓝晶电击 */
    static boolean matches(DamageSource source) {
        return source.is(SHOCK);
    }
}
