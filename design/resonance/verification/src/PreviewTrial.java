package dev.sapphirelogic.resonance.check;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

/** 在没有谐振界附加模组的启动配置里，核实独立数据包只使用内置结构类型 */
final class PreviewTrial implements TrialPlan {
    private final FieldVisit visit;
    private final boolean logic;
    private SiteFrame village;

    /** 原版预览只包含地面建筑，蓝晶逻辑预览还会带上两种高空建筑 */
    PreviewTrial(MinecraftServer server, boolean logic) {
        this.visit = new FieldVisit(server, false);
        this.logic = logic;
    }

    /** 用自然落点检查农田，确认预览包不需要附加模组的选址类型 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            boolean addon = FabricLoader.getInstance().isModLoaded("sapphirelogic_resonance");
            visit.expect(!addon, "预览试验未隔离附加模组");
            var level = visit.level;
            var clock = level.dimensionType().defaultClock().orElseThrow();
            visit.expect(level.clockManager().getInstance(clock).rate() == 2, "预览世界时钟异常");
            visit.command("gamemode spectator");
            var search = new SiteSearch(level, "echo_village");
            var start = search.open(search.find(0, 0));
            var piece = (PoolElementStructurePiece) start.getPieces().getFirst();
            var corner = new BlockPos(-33, -9, -43).rotate(piece.getRotation());
            var origin = piece.getPosition().subtract(corner);
            village = new SiteFrame(origin, piece.getRotation());
            System.out.println("PREVIEW VILLAGE " + origin + " " + piece.getRotation());
            String position = village.pose(-25, 45, 58, 2, 4, 1);
            visit.command("execute in sapphirelogic:resonance run tp @s " + position);
        }
        if (tick == 172) {
            CacheCheck.village(visit, village);
            var water = visit.level.getBlockState(village.at(25, 0, 39));
            var plot = visit.level.getBlockState(village.at(26, 0, 39));
            visit.expect(water.is(Blocks.WATER), "预览农田缺水");
            visit.expect(plot.is(Blocks.FARMLAND), "预览农田缺失");
            if (logic) {
                surveySky("tide_station", 250);
                surveySky("tide_court", 255);
            }
            visit.command("tp @s " + village.pose(-12, 16, 36, 4, 6, -8));
        }
        if (tick == 265) {
            return visit.report();
        }
        return false;
    }

    /** 检查内置拼图在这两个模板上的实际底面高度 */
    private void surveySky(String name, int expected) {
        var search = new SiteSearch(visit.level, name);
        var record = search.open(search.find(0, 0));
        int floor = record.getBoundingBox().minY();
        System.out.println("PREVIEW SKY " + name + " floor=" + floor);
        visit.expect(floor == expected, "高空模板高度错误 " + name);
    }

    /** 俯视村庄并走近磨坊检查地势 */
    @Override
    public int photo(int tick, int previous) {
        if (tick >= 155 && previous < 155) {
            return 155;
        }
        if (tick >= 250 && previous < 250) {
            return 250;
        }
        return 0;
    }
}
