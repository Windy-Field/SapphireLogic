package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.ClockworkSoldier;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 在谐振界分别验证发条兵的栖息地、单次电击、躲避和真实追击 */
final class SoldierTrial implements TrialPlan {
    private static final String SOLDIER = "sapphirelogic_resonance:clockwork_soldier";
    private static final int[] PHOTOS = {115, 130, 152, 168, 192, 218, 234, 258, 286, 315, 350, 383};
    private final FieldVisit visit;
    private final CombatRoom room;
    private final ServerPlayer player;
    private ClockworkSoldier first;
    private ClockworkSoldier second;
    private int dodge;
    private int warning;
    private int hit;

    /** 只改动本次测试新建的高空房间 */
    SoldierTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        room = new CombatRoom(visit.level);
        player = visit.player;
    }

    /** 跟随真实起手刻和受伤刻截图，检查关节与触电图标 */
    @Override
    public int photo(int tick, int previous) {
        if (tick > previous && warning > 0 && tick >= warning && tick <= warning + 16) {
            return tick;
        }
        for (int photo : PHOTOS) {
            if (previous < photo && tick >= photo && tick < photo + 6) {
                return photo;
            }
        }
        return 0;
    }

    /** 固定距离的伤害试验与怪物自主寻路分开，避免碰撞改变测量条件 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("difficulty normal");
            visit.command("gamemode spectator");
            visit.command("execute in sapphirelogic:resonance run tp @s 0.5 161 4.5 180 10");
        }
        if (tick == 75) {
            room.build();
        }
        if (tick == 90) {
            first = (ClockworkSoldier) room.create(SOLDIER, -0.9, 0, -16);
            second = (ClockworkSoldier) room.create(SOLDIER, 0.9, 0, 16);
            var brute = room.create("minecraft:piglin_brute", 10, -5, 0);
            double standard = brute.getAttributeValue(Attributes.ATTACK_DAMAGE);
            double damage = first.getAttributeValue(Attributes.ATTACK_DAMAGE);
            visit.expect(damage == 2 && damage * 1.32 < standard, "满甲电击过强");
            visit.expect(first.getMaxHealth() == 12, "发条兵血量不符");
            visit.expect(first.shouldDropExperience(), "野外个体缺少经验");
            System.out.println("SOLDIER DAMAGE=" + damage + " BRUTE=" + standard);
            brute.discard();
        }
        if (tick == 121) {
            visit.command("tp @s 0.5 160.55 3.4 180 7");
        }
        if (tick == 138) {
            visit.command("tp @s 0.5 161 1.35 180 0");
            visit.command("gamemode survival");
            player.getFoodData().setFoodLevel(10);
        }
        if (tick == 150) {
            Vec3 motion = player.getDeltaMovement();
            shock(2);
            visit.expect(!second.doHurtTarget(visit.level, player), "同刻重复触电");
            visit.expect(motion.equals(player.getDeltaMovement()), "电叉造成了击退");
            visit.expect(player.getHealth() == 18, "双击扣血错误");
        }
        if (tick == 165) {
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.COPPER_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.COPPER_BOOTS));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 4));
            shock(2.64F);
        }
        if (tick == 184) {
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            float health = player.getHealth();
            visit.expect(!first.doHurtTarget(visit.level, player), "皮革靴没有挡住电叉");
            visit.expect(player.getHealth() == health && !shocked(), "绝缘时仍有伤害或触电效果");
        }
        if (tick == 199) {
            visit.command("tp @s 0.5 161 9 180 10");
        }
        if (tick == 210) {
            visit.expect(!first.hasLineOfSight(player), "石柱没有遮挡视线");
            visit.expect(!first.doHurtTarget(visit.level, player), "电叉伤到了掩体后的玩家");
            // 中间一排在第七格有柱子，走到右侧的通道测量空地追击
            visit.command("tp @s 3.5 161 4.5 180 10");
            prepareChase();
        }
        if (tick > 210 && tick < 401) {
            chase(tick);
        }
        if (tick == 401) {
            visit.expect(dodge > 0 && warning > 0 && hit > 0, "没有完成闪避后再次追击");
            room.clear();
            visit.command("gamemode spectator");
            visit.command("time of sapphirelogic:resonance set 18000");
        }
        if (tick == 415) {
            survey("chime_ridges");
        }
        if (tick == 435) {
            survey("verdigris_flats");
        }
        if (tick == 450) {
            return visit.report();
        }
        return false;
    }

    /** 同时核实真实扣血、伤害种类、独立图标和减速 */
    private void shock(float damage) {
        float before = player.getHealth();
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        boolean success = first.doHurtTarget(visit.level, player);
        float loss = before - player.getHealth();
        visit.expect(success && Math.abs(loss - damage) < 0.001F, "实际电击伤害错误 " + loss);
        var source = player.getLastDamageSource();
        visit.expect(source != null && WireShock.electrical(source), "伤害没有走蓝晶触电规则");
        visit.expect(shocked() && player.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "缺少触电减速");
        System.out.println("SOLDIER SHOCK=" + loss + " hp=" + player.getHealth());
    }

    /** 检查真正的触电效果，防止用缓慢药水代替 */
    private boolean shocked() {
        for (var effect : player.getActiveEffects()) {
            if (effect.getEffect().is(Identifier.parse("sapphirelogic:shock"))) {
                return effect.showIcon() && effect.getDuration() > 0;
            }
        }
        return false;
    }

    /** 换成没有装备的生存玩家，留下一个自行寻路的发条兵 */
    private void prepareChase() {
        room.clear();
        player.setHealth(20);
        player.removeAllEffects();
        EquipmentSlot[] armor = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (var slot : armor) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        first = (ClockworkSoldier) room.create(SOLDIER, 3, -1, 0);
        first.setNoAi(false);
    }

    /** 第一叉蓄力后退开，第二次停在原地，核对警示和放电间隔 */
    private void chase(int tick) {
        if (hit > 0) {
            return;
        }
        if (tick % 30 == 0) {
            System.out.println("SOLDIER PATH " + tick + " " + first.position() + " visible="
                    + first.hasLineOfSight(player) + " target=" + (first.getTarget() == player));
        }
        if (dodge == 0 && first.isBright()) {
            dodge = tick;
            visit.command("tp @s 3.5 161 8.5 180 12");
        }
        if (dodge > 0 && tick == dodge + 13) {
            visit.expect(player.getHealth() == 20, "退开后仍被击中");
        }
        if (dodge > 0 && tick > dodge + 13 && first.isBright() && warning == 0) {
            warning = tick;
        }
        if (player.getHealth() < 20) {
            hit = tick;
            visit.expect(warning > 0 && hit - warning == 10, "电叉预警时间不对 " + (hit - warning));
            visit.expect(player.getHealth() == 18 && shocked(), "自主攻击没有触电");
            System.out.println("SOLDIER DODGED=" + dodge + " WARN=" + warning + " HIT=" + hit);
            first.hurtServer(visit.level, player.damageSources().playerAttack(player), 40);
            AABB area = first.getBoundingBox().inflate(2);
            int copper = 0;
            for (ItemEntity drop : visit.level.getEntitiesOfClass(ItemEntity.class, area)) {
                if (drop.getItem().is(Items.COPPER_NUGGET)) {
                    copper = copper + drop.getItem().getCount();
                }
            }
            visit.expect(copper >= 1 && copper <= 2, "野外发条兵掉落错误 " + copper);
        }
    }

    /** 读取目标群系的真实刷怪表，在自然地表找到满足光照、地形和空间要求的落点 */
    private void survey(String region) {
        var survey = new HabitatSurvey(visit.level, "clockwork_soldier", region, false);
        visit.expect(survey.inspect(), "找不到发条兵生成位置 " + region);
    }
}
