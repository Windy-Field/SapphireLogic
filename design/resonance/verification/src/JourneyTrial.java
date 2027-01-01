package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.function.Predicate;

/** 在自然生成的新世界里检查背包、维度和探索进度，始终由原版事件判定完成 */
final class JourneyTrial implements TrialPlan, Predicate<Holder<Biome>> {
    private static final int INTERVAL = 60;
    private static final int ARRIVAL_LIMIT = 600;
    private static final int SEARCH_RADIUS = 48;
    private static final String[] MATERIALS = {
            "sapphire", "handbook", "sapphire_dust", "signal_bridge", "sapphire_codec",
            "assembly_bench", "amethyst_oscillator", "sapphire_delay",
            "sapphirelogic_resonance:core_fragment", "sapphirelogic_resonance:flour",
            "sapphirelogic_resonance:sapphire_dynamo", "sapphirelogic_resonance:sapphire_cell",
            "sapphirelogic_resonance:resonant_lens"
    };
    private static final String[] COLLECTED = {
            "circuits", "handbook", "blue_dust", "bridge", "bench", "oscillator", "delay",
            "resonance", "flour", "resonant_lens"
    };
    private static final String[] BIOMES = {"dusk_glade", "amber_fen", "wind_terraces"};
    private static final String[] BUILDINGS = {"bell_tower", "loom_house", "tide_weir", "tide_station", "tide_court"};
    private final FieldVisit visit;
    private ResourceKey<Biome> target;
    private int arrived;

    /** 旅行从主世界开始，只在组合版的独立测试世界运行 */
    JourneyTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 先分两次收集材料，再通过短名称函数进入回声谷 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            for (String item : MATERIALS) {
                collect(item);
            }
        }
        if (tick == 45) {
            for (String name : COLLECTED) {
                visit.checkProgress(name, true);
            }
            visit.checkProgress("four_lanes", false);
            visit.checkProgress("power", false);
            visit.checkProgress("first_gate", false);
            collect("signal_post");
            collect("sapphirelogic_resonance:sapphire_motor");
        }
        if (tick == 70) {
            visit.checkProgress("four_lanes", true);
            visit.checkProgress("power", true);
            visit.checkProgress("fourth_beat", false);
            visit.command("function sapphirelogic:land");
        }
        if (arrived == 0) {
            if (visit.player.level() == visit.level && tick > 120) {
                arrived = tick;
                visit.checkProgress("fourth_beat", true);
            } else if (tick > ARRIVAL_LIMIT) {
                throw new IllegalStateException("回声谷入口没有完成传送");
            }
            return false;
        }
        return travel(tick - arrived);
    }

    /** 原版每秒检查一次位置，停留三个周期再读取进度 */
    private boolean travel(int elapsed) {
        if (elapsed % INTERVAL != 0) {
            return false;
        }
        int stop = elapsed / INTERVAL - 1;
        if (stop < BIOMES.length) {
            visit.checkProgress("three_landscapes", false);
            visitSite(biome(BIOMES[stop]));
            return false;
        }
        int index = stop - BIOMES.length;
        if (index == 0) {
            visit.checkProgress("three_landscapes", true);
        }
        if (index < BUILDINGS.length) {
            visit.checkProgress("three_outposts", index >= 3);
            SiteSearch search = new SiteSearch(visit.level, BUILDINGS[index]);
            var chunk = search.find(0, 0);
            var structure = search.open(chunk);
            var piece = structure.getPieces().getLast();
            visitSite(piece.getBoundingBox().getCenter());
            return false;
        }
        visit.checkProgress("tide_station", true);
        visit.checkProgress("tide_court", true);
        visit.checkProgress("copper_knight", false);
        visit.checkProgress("pendulum_colossus", false);
        return visit.report();
    }

    /** 从背包变动触发条件，不写进度存档 */
    private void collect(String name) {
        var stack = WorkbenchMenu.stack(name, 1);
        visit.expect(visit.player.getInventory().add(stack), "背包装不下 " + name);
    }

    /** 用与原版定位群系相同的查找接口，从野外搜索实际落点 */
    private BlockPos biome(String name) {
        Identifier id = Identifier.parse("sapphirelogic:" + name);
        target = ResourceKey.create(Registries.BIOME, id);
        BlockPos origin = new BlockPos(1520, 72, -1536);
        var found = visit.level.findClosestBiome3d(this, origin, 3200, 18, 48);
        if (found == null) {
            throw new IllegalStateException("未找到群系 " + name);
        }
        // 定位给的是附近的采样点，玩家脚下的群系还要按实际地表再核对
        BlockPos center = found.getFirst();
        for (BlockPos pos : BlockPos.spiralAround(center, SEARCH_RADIUS, Direction.EAST, Direction.SOUTH)) {
            // 未生成的区块没有高度图，先让测试世界生成这一列所在的区块
            visit.level.getChunkAt(pos);
            int ground = visit.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
            BlockPos surface = new BlockPos(pos.getX(), ground, pos.getZ());
            if (test(visit.level.getBiome(surface))) {
                System.out.println("PROGRESS BIOME " + name + " " + surface);
                return surface;
            }
        }
        throw new IllegalStateException("定位点周围没有目标群系的地表 " + name);
    }

    /** 用同一张地图的群系注册键判断搜索结果 */
    @Override
    public boolean test(Holder<Biome> candidate) {
        return candidate.is(target);
    }

    /** 飞行时停留在真实坐标，避免从浮岛落下错过原版检查 */
    private void visitSite(BlockPos point) {
        visit.level.getChunkAt(point);
        visit.player.getAbilities().flying = true;
        visit.player.onUpdateAbilities();
        visit.player.connection.teleport(point.getX() + 0.5, point.getY(), point.getZ() + 0.5, 0, 0);
        System.out.println("PROGRESS VISIT " + point);
    }

    /** 此试验只读取服务端的到访记录 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }
}
