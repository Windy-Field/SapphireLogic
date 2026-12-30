package dev.sapphirelogic.tools.wire;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** 触电使移动速度短暂降低，不覆盖原版缓慢药水的等级和时长 */
public final class ShockEffect extends MobEffect {
    private static final ResourceLocation ID = ResourceLocation.tryParse("sapphirelogic:shock");
    private static final String MODIFIER = "df2b92b7-c568-4bd0-8bc4-7311ab969628";
    private static MobEffect effect;

    /** 速度只乘一次，不会随着连续接触叠加 */
    private ShockEffect() {
        super(MobEffectCategory.HARMFUL, 0x52C8FF);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, MODIFIER, -WireShock.SPEED_PENALTY,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    /** 注册由客户端和服务端共用的状态效果 */
    static void initialize() {
        effect = Registry.register(BuiltInRegistries.MOB_EFFECT, ID, new ShockEffect());
    }

    /** 每次触电只保留一个间隔的减速，电火花由接触瞬间单独播放 */
    static void apply(LivingEntity victim) {
        // 环境效果的图标不会在倒计时结束前闪烁，连续触电时更容易辨认
        var shock = new MobEffectInstance(effect, WireShock.INTERVAL, 0, true, false, true);
        victim.addEffect(shock);
    }

    /** 穿上皮革靴后只清除触电减速 */
    static void clear(LivingEntity victim) {
        if (victim.hasEffect(effect)) {
            victim.removeEffect(effect);
        }
    }
}
