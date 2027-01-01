package dev.sapphirelogic.tools.wire;

import com.google.common.collect.MapMaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** 带电裸线的接触伤害，每个生物独立计时，踩在多格交界处也只计算一次 */
public final class WireShock {
    public static final int INTERVAL = 10;
    public static final float BASE_DAMAGE = 1;
    public static final int METAL_PERCENT = 8;
    static final double SPEED_PENALTY = 0.08;
    private static final int FULL_SUIT = 4;
    private static final int SPARKS = 9;
    private static final double SPARK_SPEED = 0.045;
    // 重生会复用实体编号，按对象本身区分两条命。弱键不会让已离场的生物长期留在内存里
    private static final Map<LivingEntity, Integer> nextHit = new MapMaker().weakKeys().makeMap();

    /** 每格线路都会收到接触通知，先检查绝缘和计时，再做比较费时的形状判断 */
    static void touch(ServerLevel level, BlockPos pos, BlockState wire, Entity entity) {
        if (!(entity instanceof LivingEntity victim) || !victim.isAlive() || !live(wire)) {
            return;
        }
        if (ready(victim) && intersects(level, pos, wire, contactBox(victim))) {
            shock(level, victim, BASE_DAMAGE);
        }
    }

    /** 电叉和裸线共用触电间隔，几只发条兵同时刺中也只结算一次 */
    public static boolean discharge(ServerLevel level, LivingEntity victim, float baseDamage) {
        if (baseDamage <= 0 || !Float.isFinite(baseDamage)) {
            return false;
        }
        if (victim.level() != level || !victim.isAlive() || !ready(victim)) {
            return false;
        }
        return shock(level, victim, baseDamage);
    }

    /** 皮革靴先于计时生效，换上靴子就能解除剩余的触电减速 */
    private static boolean ready(LivingEntity victim) {
        if (victim.isSpectator() || victim.getType() == EntityTypes.ARMOR_STAND) {
            return false;
        }
        if (victim instanceof Player player && player.isCreative()) {
            return false;
        }
        if (victim.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS)) {
            ShockEffect.clear(victim);
            return false;
        }
        Integer readyAt = nextHit.get(victim);
        return readyAt == null || victim.tickCount >= readyAt;
    }

    /** 金属增伤按件相加，伤害来源负责跳过原版减伤，生物自身的免疫仍然有效 */
    private static boolean shock(ServerLevel level, LivingEntity victim, float baseDamage) {
        nextHit.put(victim, victim.tickCount + INTERVAL);
        int percent = 100 + metalPieces(victim) * METAL_PERCENT;
        float damage = baseDamage * percent / 100;
        // 早期版本没有免击退标签，受击后恢复原速度，保留正在进行的奔跑或下落
        Vec3 movement = victim.getDeltaMovement();
        boolean hurt = ShockDamage.hurt(level, victim, damage);
        victim.setDeltaMovement(movement);
        if (hurt) {
            ShockEffect.apply(victim);
            sparks(level, victim);
        }
        return hurt;
    }

    /** 按生物体形分布火花，避免小动物和骑士共用固定高度 */
    private static void sparks(ServerLevel level, LivingEntity victim) {
        double y = victim.getY() + victim.getBbHeight() * 0.36;
        double spread = victim.getBbWidth() * 0.4;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), y, victim.getZ(),
                SPARKS, spread, victim.getBbHeight() * 0.24, spread, SPARK_SPEED);
    }

    /** 普通线装盖后绝缘，交叉点只看上层裸露的蓝晶粉，红石粉不造成电击 */
    private static boolean live(BlockState state) {
        if (state.getBlock() instanceof CrossingBlock) {
            return CrossingBlock.exposed(state);
        }
        if (state.getBlock() instanceof SapphireWireBlock) {
            return state.getValue(SapphireWireBlock.POWERED) && !state.getValue(SapphireWireBlock.COVERED);
        }
        return false;
    }

    /** 独立伤害类型供电路设备和谐振界生物区分触电与普通魔法伤害 */
    public static boolean electrical(DamageSource source) {
        return ShockDamage.matches(source);
    }

    /** 计算铁甲和铜甲的总件数，铁傀儡直接按四件处理 */
    private static int metalPieces(LivingEntity victim) {
        if (victim.getType() == EntityTypes.IRON_GOLEM) {
            return FULL_SUIT;
        }
        int count = 0;
        if (metal(victim, EquipmentSlot.HEAD, "helmet")) {
            count = count + 1;
        }
        if (metal(victim, EquipmentSlot.CHEST, "chestplate")) {
            count = count + 1;
        }
        if (metal(victim, EquipmentSlot.LEGS, "leggings")) {
            count = count + 1;
        }
        if (metal(victim, EquipmentSlot.FEET, "boots")) {
            count = count + 1;
        }
        return count;
    }

    /** 各版本按实际栏位和注册路径识别，旧版也能识别模组补充的同名铜甲 */
    private static boolean metal(LivingEntity victim, EquipmentSlot slot, String part) {
        var armor = victim.getItemBySlot(slot);
        if (armor.isEmpty()) {
            return false;
        }
        String name = BuiltInRegistries.ITEM.getKey(armor.getItem()).getPath();
        return name.equals("iron_" + part) || name.equals("copper_" + part);
    }

    /** 玩家和普通生物使用实际碰撞箱，能分开落脚的大型生物可以提供自己的脚底范围 */
    public static AABB contactBox(LivingEntity victim) {
        if (victim instanceof Footprint feet) {
            return feet.wireFootprint();
        }
        return victim.getBoundingBox();
    }

    /** 用相同的导线形状预判整只生物的脚下是否安全，避免只检查中心一格 */
    public static boolean hazardous(ServerLevel level, AABB body) {
        BlockPos low = BlockPos.containing(body.minX, body.minY, body.minZ);
        BlockPos high = BlockPos.containing(body.maxX, body.minY + 0.1, body.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
            if (!SapphireSignal.loaded(level, pos)) {
                return true;
            }
            var state = level.getBlockState(pos);
            if (live(state) && intersects(level, pos, state, body)) {
                return true;
            }
        }
        return false;
    }

    /** 复用直线、转角和爬坡段的形状，不把粉线上方整格空气算成导体 */
    private static boolean intersects(ServerLevel level, BlockPos pos, BlockState wire, AABB box) {
        AABB body = box.move(-pos.getX(), -pos.getY(), -pos.getZ());
        if (wire.getBlock() instanceof CrossingBlock) {
            WireRoute top = wire.getValue(CrossingBlock.LOWER).other();
            return TraceShape.touches(top, body);
        }
        for (AABB section : wire.getShape(level, pos).toAabbs()) {
            if (body.intersects(section)) {
                return true;
            }
        }
        return false;
    }

    /** 只改变脚底的接触范围，导线是否带电、是否有盖板仍按同一套规则检查 */
    public interface Footprint {
        /** 返回当前双脚在世界中的实际接触范围 */
        AABB wireFootprint();
    }
}
