package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.creature.Markings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 新测试世界上方搭一个临时围场，与地面的居民和其他生物分开 */
final class FieldBehavior {
    private static final AABB TEST_AREA = new AABB(-17, 157, -17, 17, 169, 17);
    private final FieldVisit visit;
    private final ServerPlayer player;
    private Mob otter;
    private Mob ram;
    private Mob prowler;
    private Mob watcher;
    private int dodged;
    private int warned;
    private int struck;
    private float startHealth;

    /** 使用本次测试的玩家和维度 */
    FieldBehavior(FieldVisit visit) {
        this.visit = visit;
        player = visit.player;
    }

    /** 保持试验顺序不变，前一组的生物在后一组开始前离开 */
    void test(int time) {
        if (time == 0) {
            visit.command("gamemode creative");
            visit.command("tp @s 0.5 161 0.5 180 10");
            visit.command("fill -15 160 -15 15 160 15 minecraft:grass_block");
            visit.command("fill -3 160 1 3 160 1 minecraft:water");
            visit.command("difficulty normal");
        }
        if (time == 10) {
            visit.command("gamemode survival");
            otter = spawn("reed_otter", 2, 0);
            ram = spawn("chime_ram", -4, -4);
        }
        if (time >= 12 && time <= 175) {
            animals(time);
        }
        if (time >= 180 && time < 350) {
            stalking(time);
        }
        if (time >= 350) {
            strike(time);
        }
    }

    /** 检查同一份鱼不能重复触发，动物也不会主动追赶路人 */
    private void animals(int time) {
        if (time == 12) {
            visit.expect(otter.getTarget() == null && ram.getTarget() == null, "neutral on arrival");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 3));
            player.interactOn(otter, InteractionHand.MAIN_HAND, Vec3.ZERO);
            player.interactOn(otter, InteractionHand.MAIN_HAND, Vec3.ZERO);
            visit.expect(player.getMainHandItem().getCount() == 2, "fish cost");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            visit.command("tp @s -9 161 -7 180 10");
        }
        if (time == 52) {
            int gifts = 0;
            for (ItemEntity gift : visit.level.getEntitiesOfClass(ItemEntity.class, TEST_AREA)) {
                ItemStack stack = gift.getItem();
                if (stack.is(Items.CLAY_BALL) || stack.is(Items.PRISMARINE_SHARD)) {
                    gifts = gifts + 1;
                }
            }
            visit.expect(gifts == 1, "otter gifts=" + gifts);
            visit.expect(otter.getTarget() == null && ram.getTarget() == null, "animals started a fight");
            visit.command("tp @s 0.5 161 0.5 180 0");
            ram.snapTo(-3, 161, 0);
            otter.snapTo(3, 161, 0);
            ram.hurtServer(visit.level, player.damageSources().playerAttack(player), 1);
            otter.hurtServer(visit.level, player.damageSources().playerAttack(player), 1);
            System.out.println("VALLEY GIFTS " + gifts);
        }
        if (time == 60) {
            visit.expect(otter.getTarget() == player && ram.getTarget() == player, "missing retaliation");
            visit.command("tp @s -12 161 -12 180 0");
        }
        if (time == 90) {
            visit.expect(otter.getTarget() == null && ram.getTarget() == null, "retaliation overran range");
            otter.discard();
            ram.discard();
            visit.command("gamemode creative");
            otter = spawn("reed_otter", 1, 0);
        }
        if (time == 110) {
            visit.expect(otter.hasHome(), "otter did not remember water");
            otter.snapTo(1.5, 161, -7.5);
        }
        if (time == 175) {
            visit.expect(otter.isWithinHome(), "otter stayed on dry land " + otter.position());
            System.out.println("VALLEY BANK " + otter.getHomePosition() + " returned=" + otter.position());
            otter.discard();
        }
    }

    /** 潜行、站起和远离时分别观察听岩兽的目标 */
    private void stalking(int time) {
        if (time == 180) {
            visit.command("tp @s 0.5 161 -8.5 0 0");
            visit.command("gamemode survival");
            prowler = spawn("echo_prowler", 0, -2);
        }
        if (time < 235) {
            player.setShiftKeyDown(true);
            prowler.snapTo(0.5, 161, -2.5);
            visit.expect(prowler.getTarget() == null, "heard sneaking player " + time);
        }
        if (time == 235) {
            player.setShiftKeyDown(false);
        }
        if (time == 308) {
            visit.expect(prowler.getTarget() == player, "did not detect walking player");
            visit.command("tp @s 8.5 161 -2.5 90 0");
        }
        if (time >= 308 && time <= 335) {
            player.setShiftKeyDown(true);
            prowler.snapTo(0.5, 161, -2.5);
        }
        if (time == 335) {
            visit.expect(prowler.getTarget() == null, "could not break pursuit");
            prowler.discard();
            player.setShiftKeyDown(false);
        }
    }

    /** 记录第一次抬锤和玩家实际掉血的时刻 */
    private void strike(int time) {
        if (time == 350) {
            visit.command("tp @s 0.5 161 -7.5 0 0");
            player.setHealth(player.getMaxHealth());
            startHealth = player.getHealth();
            watcher = spawn("rust_warden", 0, -6);
        }
        if (time < 505) {
            if (dodged == 0 && bright(watcher)) {
                dodged = time;
                visit.command("tp @s 9.5 161 -7.5 90 0");
            }
            if (dodged == 0 || time < dodged + 16) {
                return;
            }
            if (time == dodged + 16) {
                visit.expect(player.getHealth() == startHealth, "hammer hit after dodge");
                watcher.snapTo(0.5, 161, -6);
                visit.command("tp @s 0.5 161 -7.5 0 0");
            }
            if (bright(watcher) && warned == 0) {
                warned = time;
            }
            if (player.getHealth() < startHealth && struck == 0) {
                struck = time;
                visit.command("gamemode creative");
            }
        }
        if (time == 505) {
            System.out.println("VALLEY HAMMER dodge=" + dodged + " warning=" + warned + " hit=" + struck);
            visit.expect(warned > 0 && struck - warned == 12, "hammer warning interval");
            ram = spawn("chime_ram", 2, -5);
            ram.snapTo(watcher.getX() + 2, 161, watcher.getZ());
        }
        if (time == 535) {
            visit.expect(bright(ram), "ram did not warn");
            watcher.discard();
        }
        if (time == 558) {
            visit.expect(!bright(ram), "ram did not calm");
        }
    }

    /** 验证模组对外提供的状态，不把测试工具打进正式包 */
    private boolean bright(Mob mob) {
        Markings markings = (Markings) mob;
        return markings.isBright();
    }

    /** 在封闭的测试区域生成一只具备正常 AI 的生物 */
    private Mob spawn(String name, int x, int z) {
        visit.command("summon sapphirelogic_resonance:" + name + " " + x + " 161 " + z);
        return visit.find(name, TEST_AREA);
    }
}
