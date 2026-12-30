package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.ClockworkSoldier;
import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 先从钟庭试玩档副本打到首波援兵，重进后核对三次召唤和场上人数上限 */
final class SquadTrial implements TrialPlan {
    private static final String ROSTER = "trial.squad.";
    private static final int RELOAD_TICK = 95;
    private final FieldVisit visit;
    private final boolean reopening;
    private PendulumColossus boss;
    private int originalCount;
    private boolean hit;

    /** 两次检查都只读取特意复制到验收目录里的测试世界 */
    SquadTrial(MinecraftServer server, boolean reopening) {
        visit = new FieldVisit(server, false);
        this.reopening = reopening;
    }

    /** 记录外圈落点、靠近和举叉放电，回放不改变实际战斗速度 */
    @Override
    public int photo(int tick, int previous) {
        boolean capture = CourtTrial.REEL || tick == 102 || tick == 114 || tick == 155;
        if (capture && !reopening && tick >= 92 && tick < 188 && tick > previous) {
            return tick;
        }
        return 0;
    }

    /** 玩家和巨像从实际存档恢复，只缩短打到半血前的时间 */
    @Override
    public boolean advance(int tick) {
        if (tick == 25) {
            AABB court = visit.player.getBoundingBox().inflate(32);
            var bosses = visit.level.getEntitiesOfClass(PendulumColossus.class, court);
            visit.expect(bosses.size() == 1, "没有在钟庭入口找到巨像");
            if (bosses.size() != 1) {
                return visit.report();
            }
            boss = bosses.getFirst();
            visit.player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 4, false, false));
        }
        if (boss == null) {
            return false;
        }
        if (reopening) {
            if (tick % 40 == 25) {
                stepInside();
            }
            return review(tick);
        }
        return battle(tick);
    }

    /** 站在外圈迎战。抗性提升挡住巨像的普通攻击，电叉仍按实际触电规则扣血 */
    private boolean battle(int tick) {
        var player = visit.player;
        if (tick == 25) {
            stepInside();
        }
        if (tick == 35) {
            player.interactOn(boss, InteractionHand.MAIN_HAND, Vec3.ZERO);
            boss.setHealth(150);
            player.getFoodData().setFoodLevel(10);
        }
        if (tick == 110) {
            List<ClockworkSoldier> group = squad();
            originalCount = group.size();
            visit.expect(originalCount >= 4 && originalCount <= 6, "首波出兵数量不对 " + originalCount);
            if (group.isEmpty()) {
                return visit.report();
            }
            for (ClockworkSoldier soldier : group) {
                soldier.addTag(ROSTER + originalCount);
                visit.expect(soldier.canAttack(player), "守卫无法选中场内生存玩家");
            }
            faceSquad(group.getFirst());
        }
        if (tick >= 110 && !hit && player.getHealth() < 20) {
            var source = player.getLastDamageSource();
            if (source != null && WireShock.electrical(source)) {
                hit = true;
                System.out.println("SQUAD CONTACT tick=" + tick + " hp=" + player.getHealth());
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            }
        }
        if (tick == 191 || tick == 219) {
            stepInside();
        }
        if (tick == 226) {
            visit.expect(hit, "召来的士兵没有主动接近玩家并放电");
            verify(originalCount);
            System.out.println("SQUAD SAVE " + originalCount);
            return visit.report();
        }
        return false;
    }

    /** 复查存档时回到场内，防止站桩的测试玩家被地波推出挑战范围 */
    private void stepInside() {
        Vec3 near = boss.position().add(0, 0, 5);
        visit.player.setDeltaMovement(Vec3.ZERO);
        visit.player.connection.teleport(near.x, near.y, near.z, 180, -15);
    }

    /** 沿士兵和巨像的连线退到外圈，不改动士兵的位置、目标和寻路 */
    private void faceSquad(ClockworkSoldier soldier) {
        Vec3 direction = soldier.position().subtract(boss.position()).horizontal().normalize();
        Vec3 position = boss.position().add(direction.scale(20));
        float yaw = (float) Math.toDegrees(Math.atan2(direction.x, -direction.z));
        visit.player.connection.teleport(position.x, position.y, position.z, yaw, -9);
    }

    /** 读档后保留首波，先让后两波各等一轮，再清出足够的空位 */
    private boolean review(int tick) {
        int elapsed = tick - RELOAD_TICK;
        if (elapsed == 0) {
            originalCount = squad().size();
            visit.expect(originalCount >= 4 && originalCount <= 6, "读档后队伍人数错误 " + originalCount);
            verify(originalCount);
            boss.setHealth(100);
        }
        if (elapsed == 160) {
            verify(originalCount);
            leaveTwo();
        }
        if (elapsed == 310) {
            checkReinforcement(2);
            boss.setHealth(50);
        }
        if (elapsed == 460) {
            visit.expect(squad().size() == 6, "没有等到腾出四个位置");
            leaveTwo();
        }
        if (elapsed == 595) {
            checkReinforcement(3);
            leaveTwo();
        }
        if (elapsed == 735) {
            visit.expect(squad().size() == 2, "三波结束后又召来新兵");
            visit.pose("clockwork_soldier", boss.getX(), boss.getY(), boss.getZ() + 7, 0);
            boss.setHealth(1);
            var damage = visit.player.damageSources().playerAttack(visit.player);
            visit.expect(boss.hurtServer(visit.level, damage, 2), "没有通过近战击败巨像");
        }
        if (elapsed == 760) {
            var group = squad();
            visit.expect(group.size() == 1 && group.getFirst().entityTags().contains("vale_photo"),
                    "巨像退场后应只留下独立生成的发条兵");
            System.out.println("SQUAD REOPEN " + originalCount + " survivors=" + group.size());
            return visit.report();
        }
        return false;
    }

    /** 每次留两名老兵，确保后面能放下四名新兵，不允许只补一两人 */
    private void leaveTwo() {
        var damage = visit.player.damageSources().playerAttack(visit.player);
        var group = squad();
        for (int index = 2; index < group.size(); index = index + 1) {
            group.get(index).hurtServer(visit.level, damage, 30);
        }
    }

    /** 统计场内仍在活动的发条兵，核对四人下限与六人上限 */
    private void checkReinforcement(int wave) {
        var group = squad();
        visit.expect(group.size() == 6, "第 " + wave + " 波后场上应有六人，实际 " + group.size());
        System.out.println("SQUAD WAVE " + wave + " total=" + group.size());
    }

    /** 逐个检查实体自带的标签，防止人数相同但换了一批士兵 */
    private void verify(int expected) {
        var group = squad();
        visit.expect(group.size() == expected, "本场队伍数量有变化 " + group.size());
        for (ClockworkSoldier soldier : group) {
            visit.expect(soldier.entityTags().contains(ROSTER + originalCount), "出现了名单以外的个体");
            visit.expect(!soldier.shouldDropExperience(), "读档后失去了召唤者信息");
        }
    }

    /** 只取钟盘内的实际个体，过滤钟庭以外的自然生物 */
    private List<ClockworkSoldier> squad() {
        var area = new AABB(boss.blockPosition()).inflate(23, 4, 23);
        return visit.level.getEntitiesOfClass(ClockworkSoldier.class, area);
    }
}
