package dev.sapphirelogic.verification.signals;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/** 让各组实验共享同一个世界和时钟，不依赖客户端帧率或系统时间 */
public final class Experiment implements Runnable {
    private static final int PREPARE_TICKS = 16;
    private static final int FIRST_HEIGHT = 104;
    private static final int GROUP_GAP = 48;
    private final GameTestHelper game;
    private final ServerLevel level;
    private final List<TestGroup> groups = new ArrayList<>();
    private final TestArea area;
    private final ReaderCheck reader;
    private final MemoryCheck memory;
    private final DelayCheck delays;
    private final ShockCheck shock;
    private final CrossingCheck crossings;
    private final PostCheck posts;
    private final TestGroup layouts;
    private final Results results = new Results();
    private final long start;
    private boolean readerComplete;
    private int frame;
    private boolean finished;

    /** 四组电路同时运行，分别使用互不接触的高度范围 */
    public Experiment(GameTestHelper game) {
        this.game = game;
        this.level = game.getLevel();
        String suite = System.getProperty("signal.lab.suite");
        int base = FIRST_HEIGHT;
        if (suite.equals("load")) {
            layouts = new TestGroup(level, results, TestPlan.terrainChanges(), base + 3 * GROUP_GAP, suite);
        } else {
            for (List<Scenario> plan : TestPlan.create()) {
                groups.add(new TestGroup(level, results, plan, base, suite));
                base = base + GROUP_GAP;
            }
            // 复用上一组的场地，等各组拆完再检查平移和四位传输
            layouts = new TestGroup(level, results, TestPlan.layouts(), base - GROUP_GAP, suite);
        }
        System.out.println("LAB START " + suite + " " + System.getProperty("user.dir"));
        this.area = new TestArea(level);
        this.reader = new ReaderCheck(level);
        memory = new MemoryCheck(level);
        delays = new DelayCheck(level);
        shock = new ShockCheck(level);
        crossings = new CrossingCheck(level);
        posts = new PostCheck(level);
        start = level.getGameTime();
    }

    /** 每个游戏刻只调用一次。若出现跳刻或区块未载入，拒绝继续统计 */
    public void run() {
        if (finished) {
            return;
        }
        long elapsed = level.getGameTime() - start;
        if (elapsed != frame) {
            throw new IllegalStateException("采样不连续，预期 " + frame + "，实际 " + elapsed);
        }
        frame = frame + 1;
        if (frame <= PREPARE_TICKS || !area.isReady()) {
            return;
        }
        area.check();
        if (!readerComplete) {
            readerComplete = reader.finished();
            return;
        }
        if (!delays.finished()) {
            return;
        }
        if (!memory.finished()) {
            return;
        }
        if (!crossings.finished()) {
            return;
        }
        if (!posts.finished()) {
            return;
        }
        if (!shock.finished()) {
            return;
        }
        boolean running = false;
        int cases = 0;
        for (TestGroup group : groups) {
            if (group.advance()) {
                running = true;
            }
            cases = cases + group.completed();
        }
        if (!running && !layouts.advance()) {
            finished = true;
            cases = cases + layouts.completed();
            area.release();
            results.finish(cases, frame);
            game.succeed();
        }
    }
}
