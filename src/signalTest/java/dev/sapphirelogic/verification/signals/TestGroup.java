package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/** 让每个场景轮流使用同一批位置，以相同的预热时间做四次旋转 */
final class TestGroup {
    private static final int GRID = 8;
    private static final int LAYER_GAP = 12;
    private static final int SETTLE_TICKS = 14;
    private static final int BREAK_TICKS = 6;
    private static final int CHUNK = 16;
    private static final Direction[] DIRECTIONS = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    private final ServerLevel level;
    private final List<Scenario> plan;
    private final List<Circuit> boards = new ArrayList<>();
    private final List<BlockPos> anchors = new ArrayList<>();
    private final Results results;
    private int batch;
    private int tick = -SETTLE_TICKS;
    private int cases;

    /** 绑定测试场地、记录器和当前组场景 */
    TestGroup(ServerLevel level, Results results, List<Scenario> plan, int base, String suite) {
        this.level = level;
        this.results = results;
        this.plan = plan;
        positions(base, suite);
    }

    /** 各方向都复用同一组原点，每个区块内的横向位置各取一例 */
    private void positions(int base, String suite) {
        for (int x = 0; x < CHUNK; x = x + 1) {
            for (int z = 0; z < CHUNK; z = z + 1) {
                if (suite.equals("quick") && !nearEdge(x, z)) {
                    continue;
                }
                int layer = x / GRID + 2 * (z / GRID);
                int y = base + layer * LAYER_GAP;
                anchors.add(new BlockPos(coordinate(x), y, coordinate(z)));
            }
        }
    }

    /** 四角和中心足以用于开发期间的快速试跑 */
    private boolean nearEdge(int x, int z) {
        boolean edgeX = x == 0 || x == 15;
        boolean edgeZ = z == 0 || z == 15;
        if (edgeX && edgeZ) {
            return true;
        }
        return x == 8 && z == 8;
    }

    /** 同一层相邻电路的原点相距十七格，给两侧各留七格和隔离带 */
    private int coordinate(int residue) {
        int base = (residue % GRID - GRID / 2) * CHUNK;
        return base + residue;
    }

    /** 先让所有输入稳定，再逐刻施加信号和观察结果，两批之间留出排空时间 */
    boolean advance() {
        if (batch == plan.size() * DIRECTIONS.length) {
            return false;
        }
        Scenario scenario = plan.get(batch / DIRECTIONS.length);
        Direction front = DIRECTIONS[batch % DIRECTIONS.length];
        if (tick == -SETTLE_TICKS) {
            install(scenario, front);
        }
        if (tick >= 0 && tick <= scenario.lastTick) {
            scenario.sampleAll(boards, tick);
        }
        if (tick == scenario.lastTick) {
            for (Circuit board : boards) {
                board.save(results, scenario.name);
                scenario.remove(board);
            }
            cases = cases + boards.size();
            boards.clear();
        }
        if (tick == scenario.lastTick + BREAK_TICKS) {
            tick = -SETTLE_TICKS;
            batch = batch + 1;
        } else {
            tick = tick + 1;
        }
        return true;
    }

    /** 报告已完整测试的独立电路数，不按采样点重复计数 */
    int completed() {
        return cases;
    }

    /** 在相同的原点列表旋转电路，只有平移试验才改变原点 */
    private void install(Scenario scenario, Direction front) {
        if (front == Direction.NORTH) {
            System.out.println("LAB CASE " + scenario.name + " tick=" + level.getGameTime());
        }
        for (BlockPos center : anchors) {
            Circuit board = new Circuit(level, center.offset(scenario.shift), front);
            scenario.build(board);
            boards.add(board);
        }
    }
}
