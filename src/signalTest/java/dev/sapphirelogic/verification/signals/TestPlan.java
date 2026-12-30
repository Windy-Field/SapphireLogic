package dev.sapphirelogic.verification.signals;

import java.util.ArrayList;
import java.util.List;

/** 选择真实服务器要搭建的电路，检查程序只在测试模组中运行 */
final class TestPlan {
    /** 分组可以减少等待时间。同一类对照实验依次使用完全相同的坐标 */
    static List<List<Scenario>> create() {
        List<List<Scenario>> plan = new ArrayList<>();
        plan.add(pulses());
        plan.add(gates());
        plan.add(feedback());
        plan.add(devices());
        return plan;
    }

    /** 先用可控的脉冲确认时长，再改变两只门的间距 */
    private static List<Scenario> pulses() {
        List<Scenario> cases = new ArrayList<>();
        cases.add(new PulseLine());
        cases.add(new ButtonPulse(true));
        cases.add(new ButtonPulse(false));
        for (int gap : new int[]{0, 1, 2, 5}) {
            cases.add(new Spacing(gap));
        }
        return cases;
    }

    /** 两种写入顺序覆盖六种双输入门。非门由脉冲组单独测试 */
    private static List<Scenario> gates() {
        List<Scenario> cases = new ArrayList<>();
        for (String gate : List.of("and", "nand", "or", "nor", "xor", "xnor")) {
            cases.add(new GateInputs(gate, false));
            cases.add(new GateInputs(gate, true));
        }
        return cases;
    }

    /** 时钟、锁存器、等长分支和上升沿检测 */
    private static List<Scenario> feedback() {
        List<Scenario> cases = new ArrayList<>();
        for (int side : new int[]{1, -1}) {
            cases.add(new EdgeDetector(side, 1));
            cases.add(new EdgeDetector(side, 3));
            cases.add(new SplitPath(side));
        }
        cases.add(new Latch(false));
        cases.add(new Latch(true));
        cases.add(new RingClock());
        cases.add(new Latch(false, true));
        cases.add(new Latch(true, true));
        return cases;
    }

    /** 用受控的强度和宽度测试爬坡、断线、火把、原版执行器和红蓝转换 */
    private static List<Scenario> devices() {
        List<Scenario> cases = new ArrayList<>();
        cases.add(new MultiSource());
        cases.add(new WireTerrain("flat", 0, false));
        cases.add(new WireTerrain("step", 1, false));
        cases.add(new WireTerrain("stairs", 2, false));
        cases.add(new WireTerrain("wall", 2, true));
        cases.add(new Isolation());
        for (boolean mode : new boolean[]{true, false}) {
            cases.add(new TorchLine(mode));
            cases.add(new Bridge(mode));
            cases.add(new Codec(mode));
        }
        return cases;
    }

    /** 在同一台检测器的第二个脉冲前后改动地形，前后两次脉冲作为原地对照 */
    static List<Scenario> terrainChanges() {
        List<Scenario> cases = new ArrayList<>();
        cases.add(new EdgeDetector("quiet", false, 0, 0, 0));
        cases.add(new TerrainChange("outside", 256, 18, false, false));
        cases.add(new TerrainChange("settled", 256, 15, true, false));
        cases.add(new TerrainChange("earlier", 256, 17, true, false));
        cases.add(new TerrainChange("single", 1, 18, true, false));
        cases.add(new TerrainChange("eight", 8, 18, true, false));
        cases.add(new TerrainChange("all", 256, 18, true, false));
        cases.add(new TerrainChange("after", 256, 18, true, true));
        return cases;
    }

    /** 所有其他场景结束后单独运行，分别比较放置次序、平移和接线柱的传输 */
    static List<Scenario> layouts() {
        List<Scenario> cases = new ArrayList<>();
        cases.add(new EdgeDetector("base", false, 0, 0, 0));
        cases.add(new EdgeDetector("repeat", false, 0, 0, 0));
        cases.add(new EdgeDetector("reverse", true, 0, 0, 0));
        cases.add(new EdgeDetector("east", false, 1, 0, 0));
        cases.add(new EdgeDetector("up", false, 0, 1, 0));
        cases.add(new EdgeDetector("south", false, 0, 0, 1));
        cases.add(new EdgeDetector("origin", false, -4, 0, -4));
        cases.add(new PostRun(true));
        cases.add(new PostRun(false));
        cases.add(new PostGap());
        return cases;
    }
}
