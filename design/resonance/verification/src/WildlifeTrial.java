package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Bellfinch;
import dev.sapphirelogic.resonance.content.creature.GaleKite;
import dev.sapphirelogic.resonance.content.creature.Reedback;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.plant.WildCrop;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 先在自然群系核对刷怪表和落脚条件，再让真实生物在隔离草地上执行行为 */
final class WildlifeTrial implements TrialPlan {
    private static final BlockPos BED = new BlockPos(0, 161, 0);
    private static final int[] FRAMES = {135, 169, 242, 286, 354, 430, 467, 566};
    private final FieldVisit visit;
    private Bellfinch finch;
    private Reedback turtle;
    private GaleKite kite;
    private int warning;
    private int contact;

    /** 确保使用测试角色与本次服务器对应的维度 */
    WildlifeTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 相机只做近景记录，展示时短暂固定站位，行为检查恢复原版 AI */
    @Override
    public int photo(int tick, int previous) {
        for (int frame : FRAMES) {
            if (tick >= frame && tick < frame + 8 && previous < frame) {
                return frame;
            }
        }
        return 0;
    }

    /** 三种生物分开测试，猛禽最后出场 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("difficulty normal");
            visit.command("gamemode spectator");
            visit.command("execute in sapphirelogic:resonance run tp @s 0.5 161.3 4 180 16");
            visit.command("time of sapphirelogic:resonance set 2200");
        }
        if (tick == 62) {
            visit.command("fill -13 160 -13 13 160 13 minecraft:grass_block");
            visit.command("fill -7 160 -7 7 160 -3 minecraft:water");
            visit.command("fill -11 161 -8 11 166 -8 minecraft:oak_leaves[persistent=true]");
            visit.command("fill -9 161 -6 9 161 -6 minecraft:lily_pad");
            visit.command("fill -6 161 -7 -6 166 -7 minecraft:dark_oak_log");
            visit.command("fill 4 161 -7 4 166 -7 minecraft:dark_oak_log");
            visit.command("fill 0 161 -7 2 163 -7 minecraft:cherry_leaves[persistent=true]");
            visit.command("fill -3 161 -2 -2 161 -2 sapphirelogic_resonance:amber_reed[age=2]");
            visit.command("setblock 2 161 -2 sapphirelogic_resonance:dusk_bell[age=2]");
            visit.command("fill -8 161 0 -3 161 0 sapphirelogic_resonance:amber_reed[age=2]");
            visit.command("fill 3 161 -1 8 161 -1 sapphirelogic_resonance:dusk_bell[age=2]");
            visit.command("fill -8 161 -2 -5 161 -2 sapphirelogic_resonance:windplume[age=2]");
            visit.command("weather clear");
            // 暂停自然随机生长，确保花苞只会因授粉升一级
            visit.command("gamerule minecraft:random_tick_speed 0");
            habitat("bellfinch", "dusk_glade");
            habitat("reedback", "amber_fen");
        }
        if (tick < 318) {
            pollination(tick);
        } else if (tick < 505) {
            shell(tick);
        } else if (tick < 750) {
            hunting(tick);
        }
        if (tick == 750) {
            return visit.report();
        }
        return false;
    }

    /** 不能把手动拍摄的个体计为自然生成证据 */
    private void habitat(String name, String region) {
        var survey = new HabitatSurvey(visit.level, name, region, false);
        visit.expect(survey.inspect(), "群系刷怪候选点 " + name);
    }

    /** 花朵只差一级时让雀鸟访问，对比禁用破坏和允许授粉两次结果 */
    private void pollination(int tick) {
        if (tick == 98 || tick == 208) {
            boolean enabled = tick == 208;
            var level = visit.level;
            level.getGameRules().set(GameRules.MOB_GRIEFING, enabled, level.getServer());
            var plant = BuiltInRegistries.BLOCK.getValue(ValleyBlocks.id("dusk_bell"));
            level.setBlock(BED, plant.defaultBlockState().setValue(WildCrop.AGE, 1), Block.UPDATE_ALL);
            finch = (Bellfinch) spawn("bellfinch", 0.5, 162.1, 0.45, -15);
            visit.command("tp @s -0.68 161.04 2.96 -154 8");
        }
        if (tick == 144 || tick == 218) {
            finch.setNoAi(false);
        }
        if (tick == 192 || tick == 302) {
            int age = visit.level.getBlockState(BED).getValue(WildCrop.AGE);
            System.out.println("FAUNA POLLEN tick=" + tick + " age=" + age);
            if (tick == 192) {
                visit.expect(age == 1, "禁用生物破坏时仍然授粉");
            } else {
                visit.expect(age == 2, "没有为花苞授粉");
            }
            finch.discard();
            visit.level.removeBlock(BED, false);
        }
    }

    /** 刷子连用两次只得到一份材料，遇袭后先缩壳再恢复 */
    private void shell(int tick) {
        if (tick == 320) {
            visit.command("gamemode creative");
            visit.command("tp @s 1.98 161 3.45 153 20");
            turtle = (Reedback) spawn("reedback", 0.5, 161, 0.5, -7);
        }
        if (tick == 371) {
            var player = visit.player;
            visit.expect(turtle.hasHarvest(), "芦穗初始状态错误");
            var brush = new ItemStack(Items.BRUSH);
            player.setItemInHand(InteractionHand.MAIN_HAND, brush);
            player.interactOn(turtle, InteractionHand.MAIN_HAND, Vec3.ZERO);
            player.interactOn(turtle, InteractionHand.MAIN_HAND, Vec3.ZERO);
            int count = 0;
            var box = new AABB(BED).inflate(2);
            var reed = BuiltInRegistries.ITEM.getValue(ValleyBlocks.id("amber_reed"));
            for (ItemEntity drop : visit.level.getEntitiesOfClass(ItemEntity.class, box)) {
                if (drop.getItem().is(reed)) {
                    count = count + drop.getItem().getCount();
                }
            }
            visit.expect(count == 1, "刷芦穗掉落数量错误 " + count);
            visit.expect(!turtle.hasHarvest(), "刷过的龟背还显示芦穗");
            System.out.println("FAUNA BRUSH " + count + " visible=" + turtle.hasHarvest());
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            turtle.setNoAi(false);
            turtle.hurtServer(visit.level, turtle.damageSources().generic(), 1);
        }
        if (tick == 385) {
            visit.expect(turtle.isBright(), "受击后未缩壳");
        }
        if (tick == 490) {
            visit.expect(!turtle.isBright(), "龟没有从壳中出来");
            turtle.discard();
            visit.command("time of sapphirelogic:resonance set 18000");
        }
    }

    /** 俯冲应留出反应时间，命中只能发生在警告之后 */
    private void hunting(int tick) {
        if (tick == 505) {
            habitat("gale_kite", "wind_terraces");
            visit.command("time of sapphirelogic:resonance set 1800");
            kite = (GaleKite) spawn("gale_kite", 0.5, 163.15, 0.5, -8);
            visit.command("tp @s 1.9 161.9 4.86 162 0");
        }
        if (tick == 590) {
            visit.command("tp @s 0.5 161 6.5 180 -16");
            visit.command("gamemode survival");
            kite.snapTo(0.5, 165, 0.5);
            kite.setNoAi(false);
            kite.setTarget(visit.player);
        }
        if (tick >= 590 && tick < 712) {
            if (warning == 0 && kite.isBright()) {
                warning = tick;
            }
            if (contact == 0 && visit.player.getHealth() < visit.player.getMaxHealth()) {
                contact = tick;
            }
        }
        if (tick == 713) {
            System.out.println("FAUNA DIVE warning=" + warning + " hit=" + contact);
            visit.expect(warning > 0 && contact >= warning + 22, "俯冲缺少预警或没有命中");
            kite.discard();
            visit.command("gamemode creative");
        }
    }

    /** 只为行为试验安排单只动物，保留服务端的实际受击、交互和伤害流程 */
    private Mob spawn(String name, double x, double y, double z, float yaw) {
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(ValleyBlocks.id(name));
        Mob mob = (Mob) type.create(visit.level, EntitySpawnReason.COMMAND);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.snapTo(x, y, z);
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        visit.level.addFreshEntity(mob);
        return mob;
    }
}
