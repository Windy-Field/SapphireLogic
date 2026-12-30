package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** 试玩存档保留三处断点、全部盖板和满血的骑士。复查时不会替玩家操作任何机关 */
final class ForgePreview implements TrialPlan {
    private static final int[] SHOTS = {110, 158, 212, 262, 312, 367, 423, 480, 537, 592, 647};
    private final FieldVisit visit;
    private final boolean review;
    private final boolean kiln;
    private final EntranceCheck entrance = new EntranceCheck(22, "foundry.switch", "foundry.control");
    private volatile Foundry foundry;

    /** 只在独立客户端制作或复查试玩副本 */
    ForgePreview(MinecraftServer server, boolean review, boolean kiln) {
        visit = new FieldVisit(server, false);
        this.review = review;
        this.kiln = kiln;
    }

    /** 保留地图全景、控制柜、盔甲和夜间的实机画面 */
    @Override
    public int photo(int tick, int previous) {
        entrance.read(foundry);
        if (review && tick == 75 && previous < tick) {
            return tick;
        }
        if (!review) {
            for (int shot : SHOTS) {
                if (tick >= shot && previous < shot && tick < shot + 8) {
                    return shot;
                }
            }
        }
        return 0;
    }

    /** 只用定位接口找到锻场，不手动制造建筑或骑士 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            var search = new SiteSearch(visit.level, "induction_forge");
            foundry = new Foundry(visit, search, search.forge(kiln));
            if (!review) {
                visit.command("gamemode spectator");
                visit.command("difficulty peaceful");
                visit.command("weather clear");
                visit.command("time of sapphirelogic:resonance set 2400");
            }
        }
        if (review) {
            if (entrance.complete(tick)) {
                entrance.verify(visit);
                foundry.verify();
                return visit.report();
            }
        } else if (foundry != null) {
            foundry.inspect(tick);
            if (tick == 674) {
                entrance.verify(visit);
                foundry.verify();
                return visit.report();
            }
        }
        return false;
    }

    /** 从模板原点还原玩家起点，起点落在门拱前方的整块平台上 */
    private static final class Foundry extends ForgeFloor {
        private static final int ENTRY = 24;

        /** 锻场和钟庭都在图纸零点下面埋有一层地基 */
        Foundry(FieldVisit visit, SiteSearch search, ChunkPos position) {
            super(visit, search, position);
        }

        /** 机位在房顶之外或廊内的留空区域，最后切回生存玩家视角 */
        @Override
        void inspect(int tick) {
            if (tick == 20) {
                view(17, 29, 53, 0, 9, 0);
            }
            if (tick == 118) {
                view(0, 9, 20, 0, 5, -1);
            }
            if (tick == 170) {
                view(3, 3, 8, 0, 5, 0);
            }
            if (tick == 225) {
                view(0, 11, 0, 0, 2, -1);
            }
            if (tick == 275) {
                int column = seat(0);
                view(column, 2, -19, column, 2, PANEL);
            }
            if (tick == 328) {
                visit.command("time of sapphirelogic:resonance set 13500");
                view(-30, 24, 53, 0, 9, -2);
            }
            if (tick == 380) {
                view(-4, 3, 8, 0, 5, 0);
            }
            if (tick == 435) {
                visit.command("time of sapphirelogic:resonance set 2800");
                view(0, 5, 13, 0, 5, 0);
            }
            if (tick == 492) {
                view(8, 4, 2, 0, 5, 0);
            }
            if (tick == 550) {
                view(5, 5, -8, 0, 5, 0);
            }
            if (tick == 607) {
                equip();
                view(EntranceCheck.SPAWN_COLUMN, 2, ENTRY, -3, 4, 16);
                visit.command("difficulty normal");
                visit.command("gamemode survival");
                visit.command("spawnpoint @s");
            }
        }

        /** 每个缺口给一份蓝晶粉，另备两份改线，不提前接通线路 */
        private void equip() {
            var player = visit.player;
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            player.getInventory().add(WorkbenchMenu.stack("sapphire_dust", REPAIR_SUPPLY));
            player.getInventory().add(WorkbenchMenu.stack("handbook", 1));
            player.getInventory().add(WorkbenchMenu.stack("and_gate", 1));
            player.getInventory().add(new ItemStack(Items.BREAD, 20));
            player.getInventory().add(new ItemStack(Items.SHIELD));
            player.getInventory().add(new ItemStack(Items.IRON_SWORD));
        }

        /** 复查位置、装备、骑士和结构记录，兼顾存档读回后恢复保护 */
        private void verify() {
            var player = visit.player;
            var entry = Vec3.atBottomCenterOf(at(0, 2, ENTRY));
            var start = Vec3.atBottomCenterOf(at(EntranceCheck.SPAWN_COLUMN, 2, ENTRY));
            boolean oldEntry = player.position().distanceToSqr(entry) < 3;
            visit.expect(oldEntry || player.position().distanceToSqr(start) < 3, "锻场试玩起点不符");
            visit.expect(player.level() == visit.level && !player.isCreative() && !player.isSpectator(), "试玩模式异常");
            visit.expect(player.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS), "没有穿皮革靴");
            var dust = WorkbenchMenu.stack("sapphire_dust", 1);
            int supply = player.getInventory().countItem(dust.getItem());
            visit.expect(supply == REPAIR_SUPPLY, "维修材料数量不符 " + supply);
            var actors = visit.level.getEntitiesOfClass(CopperKnight.class, room());
            visit.expect(actors.size() == 1, "锻场骑士数量异常");
            CopperKnight knight = actors.getFirst();
            visit.expect(knight.binding().official(), "原生骑士没有取得场地资格");
            visit.expect(knight.phase() == Phase.SLEEP && knight.getHealth() == 180, "骑士提前进战或受伤");
            boolean vault = inspectFloor() < 0;
            System.out.println("FORGE PREVIEW vault=" + vault + " entry=" + entry + " center=" + at(0, 2, 0));
        }
    }
}
