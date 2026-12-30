package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.combat.ChainArc;
import dev.sapphirelogic.resonance.tools.combat.EchoPulse;
import dev.sapphirelogic.resonance.tools.creature.Markings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** 隔开伤害规则与敌人自主决策的检查，避免碰撞、无敌时间和随机寻路干扰结论 */
final class CombatTrial implements TrialPlan {
    private static final String SENTINEL = "sapphirelogic_resonance:rust_warden";
    private static final String BAT = "sapphirelogic_resonance:echo_prowler";
    private static final int[] SHOTS = {140, 169, 205, 246, 270, 313, 365, 406, 438, 471, 507, 540};
    private final FieldVisit trip;
    private final CombatRoom room;
    private final Mob[] victims = new Mob[4];
    private Mob source;
    private Mob pet;
    private Mob clerk;
    private Mob ally;
    private int firstGlow;
    private int firstHit;
    private volatile int spark;
    private volatile int sound;

    /** 试验区与村庄不在同一高度 */
    CombatTrial(MinecraftServer server) {
        trip = new FieldVisit(server, false);
        room = new CombatRoom(trip.level);
    }

    /** 在实际蓄力帧和命中帧附近拍摄 */
    @Override
    public int photo(int now, int previous) {
        for (int shot : SHOTS) {
            if (now >= shot && now < shot + 7 && shot > previous) {
                return shot;
            }
        }
        if (spark > 0 && now >= spark && now - spark < 4 && previous < spark) {
            return spark;
        }
        if (sound > 0 && now >= sound && now - sound < 4 && previous < sound) {
            return sound;
        }
        return 0;
    }

    /** 先展示外形，接着执行静态遮挡试验，然后切换到实际生存战斗 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            trip.command("difficulty normal");
            trip.command("gamemode spectator");
            trip.command("execute in sapphirelogic:resonance run tp @s 0.5 162 4 180 10");
        }
        if (tick == 80) {
            room.build();
        }
        if (tick < 325) {
            portraits(tick);
        } else if (tick < 482) {
            chains(tick);
        } else if (tick < 565) {
            pulses(tick);
        } else if (tick < 740) {
            charge(tick);
        } else if (tick < 931) {
            fire(tick);
        }
        if (tick == 940) {
            return trip.report();
        }
        return false;
    }

    /** 两个角色停留在一块地砖的两侧，随后分别转向观察者 */
    private void portraits(int tick) {
        if (tick == 100) {
            source = room.create(SENTINEL, -1.5, 0, -18);
            pet = room.create(BAT, 1.3, 0, 15);
            pet.setNoGravity(true);
            pet.snapTo(1.8, 161.65, 0.5);
        }
        if (tick == 130 || tick == 158) {
            trip.command("tp @s 0.5 161 5 180 8");
        }
        if (tick == 195) {
            trip.command("tp @s 1.8 161.1 3.3 180 12");
        }
        if (tick == 236) {
            trip.command("tp @s -1 161 3.7 180 9");
        }
        if (tick == 262) {
            trip.command("tp @s 0.5 161.25 4.5 180 12");
        }
        if (tick == 306) {
            trip.command("tp @s 2 161.1 3.1 -175 12");
        }
    }

    /** 验证正面遮挡、相邻遮挡、三次上限、伤害递减和友军保护 */
    private void chains(int tick) {
        if (tick == 325) {
            room.clear();
            source = room.create(SENTINEL, -6, 0, -90);
            for (int index = 0; index < victims.length; index = index + 1) {
                victims[index] = room.create("minecraft:husk", index * 3, 0, 45);
            }
            clerk = room.create("minecraft:villager", 1, 2, 0);
            pet = room.create("minecraft:cow", -2, 2, 15);
            ally = room.create(SENTINEL, 5, 2, 15);
            room.barrier(-3, Blocks.STONE);
            trip.command("tp @s 0.5 162.5 9.5 180 15");
        }
        if (tick == 340) {
            int count = new ChainArc(trip.level, source).release(victims[0]);
            trip.expect(count == 0, "arc crossed first wall");
            room.barrier(-3, Blocks.AIR);
            room.barrier(2, Blocks.STONE);
        }
        if (tick == 363) {
            int count = new ChainArc(trip.level, source).release(victims[0]);
            trip.expect(count == 1, "arc crossed second wall");
            room.barrier(2, Blocks.AIR);
        }
        if (tick == 395 || tick == 429 || tick == 462) {
            trip.command("tp @s 0.5 162 10 180 14");
        }
        if (tick == 404 || tick == 436 || tick == 469) {
            for (Mob mob : victims) {
                mob.setHealth(mob.getMaxHealth());
            }
            int count = new ChainArc(trip.level, source).release(victims[0]);
            float first = damage(victims[0]);
            float second = damage(victims[1]);
            float third = damage(victims[2]);
            System.out.println("BATTLE ARC count=" + count + " damage=" + first + "," + second + "," + third);
            trip.expect(count == 3 && first > second && second > third && third > 0, "arc damage");
            trip.expect(damage(victims[3]) == 0, "fourth target");
            trip.expect(damage(pet) == 0 && damage(clerk) == 0 && damage(ally) == 0, "collateral damage");
        }
    }

    /** 分别让目标躲到墙后、离开预瞄位置及留在原地 */
    private void pulses(int tick) {
        if (tick != 488 && tick != 520 && tick != 548) {
            return;
        }
        room.clear();
        source = room.create(BAT, -6, 0, -90);
        Mob target = room.create("minecraft:husk", 2, 0, 90);
        Vec3 aim = target.getBoundingBox().getCenter();
        EchoPulse pulse = new EchoPulse(source, target, aim);
        if (tick == 488) {
            room.barrier(-2, Blocks.STONE);
        }
        if (tick == 520) {
            target.snapTo(2.5, CombatRoom.FEET, 3.5);
        }
        for (int frame = 0; frame < 25; frame = frame + 1) {
            if (!pulse.advance(trip.level)) {
                break;
            }
        }
        System.out.println("BATTLE ECHO tick=" + tick + " damage=" + damage(target));
        trip.expect((damage(target) > 0) == (tick == 548), "echo trajectory " + tick);
        room.barrier(-2, Blocks.AIR);
    }

    /** 启用完整 AI，观察铜钟守卫的电火花到首次伤害间隔 */
    private void charge(int tick) {
        if (tick == 565) {
            room.clear();
            trip.command("tp @s 0.5 161 4.5 180 0");
            trip.player.setHealth(trip.player.getMaxHealth());
            source = room.create(SENTINEL, 0, -4, 0);
        }
        if (tick == 630) {
            source.setNoAi(false);
            trip.command("gamemode survival");
            source.setTarget(trip.player);
        }
        if (tick >= 630 && firstHit == 0) {
            if (((Markings) source).isBright() && firstGlow == 0) {
                firstGlow = tick;
                spark = tick + 12;
            }
            if (trip.player.getHealth() < trip.player.getMaxHealth()) {
                firstHit = tick;
                trip.command("gamemode creative");
            }
        }
        if (tick == 735) {
            System.out.println("BATTLE SENTINEL charge=" + firstGlow + " hit=" + firstHit);
            trip.expect(firstGlow > 0 && firstHit - firstGlow == 22, "sentinel attack");
            room.clear();
        }
    }

    /** 声波还要飞行数刻，命中时刻必须晚于十六刻蓄力 */
    private void fire(int tick) {
        if (tick == 740) {
            trip.command("tp @s 0.5 161 4.5 180 0");
            trip.player.setHealth(trip.player.getMaxHealth());
            source = room.create(BAT, 0, -3, 0);
            source.setNoGravity(true);
            source.snapTo(0.5, 162.35, -2.5);
            firstHit = 0;
            firstGlow = 0;
        }
        if (tick == 765) {
            trip.command("gamemode survival");
            source.setNoAi(false);
            source.setTarget(trip.player);
        }
        if (tick >= 765 && firstHit == 0) {
            if (((Markings) source).isBright() && firstGlow == 0) {
                firstGlow = tick;
                sound = tick + 21;
            }
            if (trip.player.getHealth() < trip.player.getMaxHealth()) {
                firstHit = tick;
                trip.command("gamemode creative");
            }
        }
        if (tick == 925) {
            System.out.println("BATTLE BAT aim=" + firstGlow + " hit=" + firstHit);
            trip.expect(firstGlow > 0 && firstHit - firstGlow > 16, "bat attack");
            room.clear();
        }
    }

    /** 读取伤害结果，不修改伤害计算 */
    private float damage(Mob target) {
        return target.getMaxHealth() - target.getHealth();
    }
}
