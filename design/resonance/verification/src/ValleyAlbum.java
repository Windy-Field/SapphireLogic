package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;

/** 重新打开试玩副本后检查原有居民，再到种子 1324 的四个栖息地拍摄近照 */
final class ValleyAlbum implements TrialPlan {
    private static final int PERIOD = 200;
    private static final int START = 180;
    private static final int[] SHOTS = {94, 126, 156, 186};
    private static final String[] SPECIES = {"chime_ram", "rust_warden", "reed_otter", "echo_prowler"};
    private static final BlockPos[] SITES = {
        new BlockPos(95, 77, 85), new BlockPos(275, 76, 165),
        new BlockPos(168, 64, 228), new BlockPos(233, -47, 223)
    };
    private final FieldVisit visit;
    private Villager miller;

    /** 使用同一套维度和村庄检查，摄影只操作刚解压的副本 */
    ValleyAlbum(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 各停留点从四个方向各取一张 */
    @Override
    public int photo(int time, int last) {
        if (time < START) {
            return 0;
        }
        int periodStart = time - (time - START) % PERIOD;
        for (int moment : SHOTS) {
            int shot = periodStart + moment;
            if (last < shot && time >= shot && time < shot + 9) {
                return shot;
            }
        }
        return 0;
    }

    /** 先核对打开世界时的状态，再从地表进入低处的岩洞 */
    @Override
    public boolean advance(int tick) {
        if (tick == 65) {
            visit.expect(visit.player.level() == visit.level, "wrong starting dimension");
            visit.census();
            miller = shop("miller", 6);
            shop("clockmaker", 7);
            shop("field_farmer", 6);
            shop("river_fisher", 6);
            shop("indigo_weaver", 6);
            miller.getOffers().getFirst().increaseUses();
            System.out.println("VALLEY REOPEN " + visit.player.position());
        }
        if (tick == 74) {
            visit.expect(miller.getOffers().getFirst().getUses() == 1, "stock refilled too early");
            // 独立核实工作站调用的条件和单日上限，实际作息由昼夜试验检查
            visit.expect(miller.shouldRestock(visit.level), "first stock replenishment");
            miller.restock();
            miller.getOffers().getFirst().increaseUses();
            visit.expect(!miller.shouldRestock(visit.level), "refill cooldown");
            visit.command("data merge entity " + miller.getStringUUID() + " {ValeSupply:-5000L}");
            visit.expect(miller.shouldRestock(visit.level), "second stock replenishment");
            miller.restock();
        }
        if (tick == 79) {
            int uses = miller.getOffers().getFirst().getUses();
            visit.expect(uses == 0, "restock missed");
            System.out.println("VALLEY REFILL uses=" + uses);
        }
        if (tick == 80) {
            visit.command("function sapphirelogic:resonance/land");
        }
        if (tick == 160) {
            visit.census();
            visit.command("gamemode spectator");
        }
        if (tick < START) {
            return false;
        }
        int index = (tick - START) / PERIOD;
        if (index >= SITES.length) {
            return visit.report();
        }
        int time = (tick - START) % PERIOD;
        BlockPos point = SITES[index];
        if (time == 0) {
            camera(point, 0, 4, 180, 11);
        }
        if (time == 45) {
            visit.pose(SPECIES[index], point.getX() + 0.5, point.getY(), point.getZ() + 0.5, -31);
        }
        if (time == 64) {
            camera(point, 0, 3.3, 180, 12);
        }
        if (time == 102) {
            rotate(point, 48);
            camera(point, -3.4, 0, -90, 15);
        }
        if (time == 133) {
            rotate(point, 142);
            camera(point, 0, -3.6, 0, 13);
        }
        if (time == 162) {
            rotate(point, -125);
            camera(point, 3.5, 0, 90, 13);
        }
        return false;
    }

    /** 读档后，两家店应该保留初始货单和完整库存 */
    private Villager shop(String id, int size) {
        var town = new AABB(-46, 53, -45, 62, 85, 54);
        Villager resident = (Villager) visit.find(id, town);
        visit.expect(resident.getOffers().size() == size, id + " offers");
        for (var offer : resident.getOffers()) {
            visit.expect(offer.getUses() == 0, id + " stock");
        }
        return resident;
    }

    /** 给原地拍摄的个体转身，不改变自然生成的生物 */
    private void rotate(BlockPos point, int angle) {
        var area = new AABB(point).inflate(3);
        for (Mob animal : visit.level.getEntitiesOfClass(Mob.class, area)) {
            if (animal.entityTags().contains("vale_photo")) {
                animal.setYRot(angle);
                animal.setYHeadRot(angle);
                animal.yBodyRot = angle;
            }
        }
    }

    /** 保持观察者悬停，洞内使用原版夜视观察外形 */
    private void camera(BlockPos point, double east, double south, int angle, int pitch) {
        double x = point.getX() + 0.5 + east;
        double z = point.getZ() + 0.5 + south;
        double height = point.getY() + 0.5;
        if (point.getY() < 0) {
            height = point.getY() - 0.3;
        }
        visit.command("tp @s " + x + " " + height + " " + z + " " + angle + " " + (pitch + 5));
        if (point.getY() < 0) {
            visit.command("effect give @s minecraft:night_vision 45 0 true");
        }
    }
}
