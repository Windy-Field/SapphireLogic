package dev.sapphirelogic.resonance.check;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;

/** 空手进入新维度，依次走访两座远方村庄和两座潮汐站，再回到首站看存档 */
final class WildTour implements TrialPlan {
    private static final int INTERVAL = 475;
    private static final int[] SHOTS = {195, 270, 343, 454};
    private final MinecraftServer server;
    private final FieldVisit visit;
    private final SiteSearch village;
    private final SiteSearch station;
    private ChunkPos nearVillage;
    private ChunkPos nearStation;
    private ChunkPos farVillage;
    private ChunkPos farStation;
    private Expedition current;

    /** 每次使用独立世界，不预置任何村屋或实体 */
    WildTour(MinecraftServer server) {
        this.server = server;
        visit = new FieldVisit(server, false);
        village = new SiteSearch(visit.level, "echo_village");
        station = new SiteSearch(visit.level, "tide_station");
    }

    /** 在真实服务端游戏刻上留出移动、加载、存盘和信号稳定时间 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            verifyClock();
            new SpacingAudit(visit.level).sample();
            locate();
        }
        if (tick < 25) {
            return false;
        }
        int elapsed = tick - 25;
        int index = elapsed / INTERVAL;
        int time = elapsed % INTERVAL;
        if (index == 6) {
            return visit.report();
        }
        if (time == 0) {
            visit.command("time of sapphirelogic:resonance set 1800");
            current = arrival(index);
        }
        current.inspect(time);
        return false;
    }

    /** 启动回信任务不能覆盖独立时钟，两种功能要在同一个世界生效 */
    private void verifyClock() {
        var clock = visit.level.dimensionType().defaultClock().orElseThrow();
        var time = server.clockManager().getInstance(clock);
        System.out.println("WILD CLOCK rate=" + time.rate());
        visit.expect(time.rate() == 2, "潮汐站启动后昼夜时钟异常");
    }

    /** 两个地点分处相反象限，第二站远离教学区和最初的同心环 */
    private void locate() {
        nearVillage = village.find(0, 0);
        nearStation = station.find(0, 0);
        farVillage = village.find(-32768, 65536);
        farStation = station.find(49152, -16384);
        visit.expect(!nearVillage.equals(farVillage), "远处仍然指向同一座村庄");
        visit.expect(!nearStation.equals(farStation), "远处仍然指向同一座潮汐站");
        System.out.println("WILD SEARCH villages=" + nearVillage + farVillage + " stations=" + nearStation + farStation);
    }

    /** 相隔数万格后重新访问，验证住户不会翻倍、解谜进度不会重置 */
    private Expedition arrival(int index) {
        if (index == 2) {
            return new VillageVisit(visit, village, farVillage, false);
        }
        if (index == 3) {
            return new StationVisit(visit, station, farStation, false);
        }
        if (index % 2 == 0) {
            return new VillageVisit(visit, village, nearVillage, index == 4);
        }
        return new StationVisit(visit, station, nearStation, index == 5);
    }

    /** 同时记录地形衔接、桥面接缝和机关动作，重复到访不重复截图 */
    @Override
    public int photo(int tick, int previous) {
        if (tick < 25 || tick >= 25 + INTERVAL * 4) {
            return 0;
        }
        int start = tick - (tick - 25) % INTERVAL;
        for (int shot : SHOTS) {
            int due = start + shot;
            if (previous < due && tick >= due && tick < due + 6) {
                return due;
            }
        }
        return 0;
    }
}
