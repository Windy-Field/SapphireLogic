package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** 拍摄自然生成的钟庭，最后把玩家留在入口，读档时核对物品、巨像和入口标牌 */
final class ClockPreview implements TrialPlan {
    private static final int[] SHOTS = {110, 168, 218, 268, 328, 393, 449, 502, 564, 607};
    private final FieldVisit visit;
    private final boolean review;
    private volatile Court court;
    private final EntranceCheck entrance = new EntranceCheck(18, "court.wake", "court.lamp");

    /** 试玩档和读档副本分别在独立目录运行 */
    ClockPreview(MinecraftServer server, boolean review) {
        visit = new FieldVisit(server, false);
        this.review = review;
    }

    /** 远景、入口和近景分别停留几秒，避免拍到正在载入的建筑 */
    @Override
    public int photo(int tick, int previous) {
        entrance.read(court);
        if (review && tick == 75 && previous < tick) {
            return tick;
        }
        if (!review) {
            for (int shot : SHOTS) {
                if (tick >= shot && tick < shot + 7 && previous < shot) {
                    return shot;
                }
            }
        }
        return 0;
    }

    /** 试玩世界用正常定位进入，复查时保持原有模式和背包 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            SiteSearch search = new SiteSearch(visit.level, "clock_court");
            court = new Court(visit, search, search.find(0, 0));
            if (!review) {
                visit.command("gamemode spectator");
                visit.command("difficulty peaceful");
                visit.command("weather clear");
                visit.command("time of sapphirelogic:resonance set 1550");
            }
        }
        if (review) {
            if (entrance.complete(tick)) {
                entrance.verify(visit);
                court.verify();
                return visit.report();
            }
        } else if (court != null) {
            court.inspect(tick);
            if (tick == 615) {
                entrance.verify(visit);
                court.verify();
                return visit.report();
            }
        }
        return false;
    }

    /** 玩家和镜头的位置都随实际朝向旋转 */
    private static final class Court extends Expedition {
        /** 以真实模板的第一层还原钟盘中心 */
        Court(FieldVisit visit, SiteSearch search, ChunkPos pos) {
            super(visit, search, pos, 1);
        }

        /** 先拍白天的建材，再看夜间指示灯和钟盘，最后回到早上 */
        @Override
        void inspect(int tick) {
            if (tick == 20) {
                view(25, 31, 49, 0, 14, -4);
            }
            if (tick == 120) {
                view(0, 6, 23, 0, 14, -3);
            }
            if (tick == 175) {
                view(7, 6, 15, 0, 9, 0);
            }
            if (tick == 225) {
                visit.command("time of sapphirelogic:resonance set 13600");
                view(-3, 7, 23, 0, 13, -4);
            }
            if (tick == 280) {
                view(2, 4, 16, 0, 9, 0);
            }
            if (tick == 340) {
                visit.command("time of sapphirelogic:resonance set 2800");
                view(-4, 2, 21, -4, 4, 18);
            }
            if (tick == 402) {
                view(15, 6, 0, 0, 9, 0);
            }
            if (tick == 455) {
                view(-10, 10, -14, 0, 9, 0);
            }
            if (tick == 512) {
                view(25, 31, 46, 0, 14, -4);
            }
            if (tick == 580) {
                equip();
                view(EntranceCheck.SPAWN_COLUMN, 2, 20, -3, 4, 12);
                visit.command("difficulty normal");
                visit.command("gamemode survival");
                visit.command("spawnpoint @s");
            }
        }

        /** 入场时穿铁甲，玩家可在快拍开始前换上背包里的皮革靴 */
        private void equip() {
            var player = visit.player;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            player.getInventory().add(new ItemStack(Items.IRON_SWORD));
            player.getInventory().add(new ItemStack(Items.BREAD, 16));
            player.getInventory().add(WorkbenchMenu.stack("handbook", 1));
            player.getInventory().add(new ItemStack(Items.LEATHER_BOOTS));
        }

        /** 读档不能重复生成巨像，也不能在加载时直接开战 */
        private void verify() {
            var player = visit.player;
            var bosses = visit.level.getEntitiesOfClass(PendulumColossus.class, room());
            visit.expect(bosses.size() == 1 && bosses.getFirst().phase() == Phase.SLEEP, "试玩档的巨像未休眠");
            visit.expect(player.level() == visit.level && !player.isCreative() && !player.isSpectator(), "试玩模式不符");
            var entry = Vec3.atBottomCenterOf(at(0, 2, 20));
            var start = Vec3.atBottomCenterOf(at(EntranceCheck.SPAWN_COLUMN, 2, 20));
            boolean oldEntry = player.position().distanceToSqr(entry) < 3;
            visit.expect(oldEntry || player.position().distanceToSqr(start) < 3, "玩家不在钟庭入口");
            visit.expect(player.getMainHandItem().is(Items.AMETHYST_SHARD), "缺少唤醒用的碎片");
            visit.expect(player.getInventory().contains(WorkbenchMenu.stack("handbook", 1)), "没有手册");
            visit.expect(player.getInventory().contains(new ItemStack(Items.IRON_SWORD)), "没有铁剑");
            visit.expect(player.getOffhandItem().is(Items.SHIELD), "缺少盾牌");
            visit.expect(player.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS), "入场时缺少铁靴");
            visit.expect(player.getInventory().contains(new ItemStack(Items.LEATHER_BOOTS)), "没有备用的皮革靴");
            visit.expect(bosses.size() == 1 && bosses.getFirst().binding().official(), "原生巨像没有取得场地资格");
            visit.expect(bosses.size() == 1 && bosses.getFirst().getBbHeight() > 13.9F, "巨像读档尺寸不符");
            visit.expect(bosses.size() == 1 && bosses.getFirst().getHealth() == 200, "巨像初始生命值不符");
            System.out.println("CLOCK PREVIEW entry=" + entry + " center=" + at(0, 2, 0));
        }
    }
}
