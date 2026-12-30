package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.RandomizableContainer;

import java.util.HashSet;
import java.util.Set;

/** 在相隔较远的多个区域实地检查七种浮岛，防止只在测试坐标上得到预期概率 */
final class IslandSample implements TrialPlan {
    private static final String[] ISLANDS = {
            "needle", "willow", "sky_dock", "prism_arch", "relay", "archive", "observatory"
    };
    private static final int DISTANCE = 1792;
    private static final int COLUMNS = 6;
    private static final int ROWS = 4;
    private final Set<BlockPos> visited = new HashSet<>();
    private final FieldVisit visit;
    private int checked;
    private int boxes;

    /** 只让游戏生成一批新的测试区块，不使用模板放置命令 */
    IslandSample(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 本试验在服务端查看实际方块，不需要渲染每一处远景 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 每隔四刻检查一座岛，分散加载地形的开销 */
    @Override
    public boolean advance(int tick) {
        if (tick < 20 || tick % 4 != 0) {
            return false;
        }
        int area = checked / ISLANDS.length;
        if (area == ROWS * COLUMNS) {
            int total = visited.size();
            System.out.println("ISLAND SAMPLE boxes=" + boxes + " distinct=" + total + " searches=" + checked);
            visit.expect(total >= 150, "重复定位过多");
            visit.expect(boxes > 0 && boxes < total, "所有岛的箱位都一样");
            return visit.report();
        }
        int east = (area % COLUMNS - COLUMNS / 2) * DISTANCE;
        int south = (area / COLUMNS - ROWS / 2) * DISTANCE;
        String name = ISLANDS[checked % ISLANDS.length];
        BlockPos pos = OutpostTour.inspectNearest(visit, name, east, south);
        if (visited.add(pos) && visit.level.getBlockEntity(pos) instanceof RandomizableContainer) {
            boxes = boxes + 1;
        }
        checked = checked + 1;
        return false;
    }
}
