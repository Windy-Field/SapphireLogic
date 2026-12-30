package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

/** 从固定桥头走进各间村屋，最后查看湖畔水工坊的柜架和原先放箱子的过道 */
final class RoomTour extends SiteFrame implements TrialPlan {
    private static final int INTERVAL = 34;
    private static final int DELAY = 26;
    private static final int[][] VIEWS = {
            {13, 7, -21, 18, 7, -18}, {14, 6, -18, 18, 7, -18},
            {22, 1, -13, 23, 2, -18}, {-16, 1, -17, -18, 2, -22},
            {14, 1, 28, 14, 2, 24}, {29, 1, 28, 30, 2, 24},
            {47, 1, 28, 46, 2, 24}, {18, 8, 17, 18, 9, 16},
            {6, 13, 16, 16, 6, 22}, {23, 13, 1, 17, 6, -16},
            {20, 16, 46, 23, 3, 25}
    };
    private final MinecraftServer server;
    private final WorksYard yard;
    private final FieldVisit visit;
    private int start;
    private LakeDeck workshop;

    /** 使用正常建村函数和水工坊模板，不另造测试用的房屋 */
    RoomTour(MinecraftServer server) {
        super(new BlockPos(0, 67, 0), Rotation.NONE);
        this.server = server;
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 等人物到达、地形加载和曝光稳定后截图 */
    @Override
    public int photo(int tick, int previous) {
        if (start == 0) {
            return 0;
        }
        int elapsed = tick - start;
        for (int index = 0; index < VIEWS.length; index = index + 1) {
            int moment = index * INTERVAL + DELAY;
            if (elapsed >= moment && previous < 100 + index) {
                return 100 + index;
            }
        }
        int lake = elapsed - INTERVAL * VIEWS.length;
        if (lake >= 205 && previous < 202) {
            return 202;
        }
        if (lake >= 165 && previous < 201) {
            return 201;
        }
        return 0;
    }

    /** 检查屋檐相接处的地板、墙面和箱子，确认旧的外露位置已经腾空 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("function sapphirelogic:resonance/land");
        }
        if (start == 0) {
            var storage = server.getCommandStorage().get(Identifier.parse("sapphirelogic:echo_vale"));
            if (storage.getBooleanOr("ready", false) && visit.player.level() == visit.level) {
                visit.command("gamemode spectator");
                visit.command("time of sapphirelogic:resonance set 1850");
                visit.command("weather clear");
                start = tick + 20;
            }
            return false;
        }
        int elapsed = tick - start;
        if (elapsed < 0) {
            return false;
        }
        int index = elapsed / INTERVAL;
        if (index < VIEWS.length) {
            if (elapsed % INTERVAL == 0) {
                int[] view = VIEWS[index];
                visit.command("tp @s " + pose(view[0], view[1], view[2], view[3], view[4], view[5]));
            }
            if (elapsed == 20) {
                village();
            }
            return false;
        }
        return lake(elapsed - VIEWS.length * INTERVAL);
    }

    /** 逐段检查原本被屋顶覆盖的楼板和塔台 */
    private void village() {
        for (int z = -20; z <= -12; z = z + 1) {
            visit.expect(visit.level.getBlockState(at(18, 5, z)).is(Blocks.SPRUCE_PLANKS), "磨坊二层缺失楼板 " + z);
        }
        for (int x = 15; x <= 21; x = x + 1) {
            var surface = visit.level.getBlockState(at(x, 7, 21));
            if (x == 16 || x == 20) {
                visit.expect(surface.is(Blocks.CHISELED_STONE_BRICKS), "塔台灯座被屋面覆盖 " + x);
                visit.expect(visit.level.getBlockState(at(x, 8, 21)).is(Blocks.LANTERN), "塔台缺少灯笼 " + x);
            } else {
                visit.expect(surface.is(Blocks.POLISHED_ANDESITE), "塔台地面被屋面覆盖 " + x);
            }
        }
        CacheCheck.village(visit, this);
        for (int x = 17; x <= 19; x = x + 1) {
            visit.expect(visit.level.isEmptyBlock(at(x, 9, 17)), "巡灯箱旁的通道被挡住 " + x);
        }
        System.out.println("ROOMS inspected village storage and roof joints");
    }

    /** 从真实湖面放下水工坊，正面和后排各看一次 */
    private boolean lake(int elapsed) {
        if (elapsed == 0) {
            visit.command("tp @s 1668 96 -1669");
        } else if (elapsed == 95) {
            workshop = LakeDeck.find(yard);
            workshop.assemble();
            workshop.view(3, 2, 4, 2, 2, 0);
        } else if (elapsed == 170) {
            CacheCheck.inspect(visit, workshop.at(1, 2, -4), "waterworks", null);
            visit.expect(visit.level.isEmptyBlock(workshop.at(5, 1, 1)), "升降台旁仍有箱子");
            workshop.view(2, 1, -1, 1, 3, -4);
        } else if (elapsed == 222) {
            return visit.report();
        }
        return false;
    }
}
