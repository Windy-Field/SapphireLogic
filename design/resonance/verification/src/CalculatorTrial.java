package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Rotation;

import java.util.HashMap;
import java.util.Map;

/** 在独立的教学世界实际按下蓝晶按钮，比较门电路送到灯屏的读数 */
final class CalculatorTrial implements TrialPlan {
    private static final BlockPos ORIGIN = new BlockPos(256, 264, 0);
    private static final int GAP = 25;
    private static final int FAST_GAP = 4;
    private static final int REPEAT = SapphireButton.PULSE_TICKS + 1;
    private static final int FIRST = 182;
    private static final int[] VIEWS = {64, 83, 98, 128, 168};
    private static final int READ_BACK = 10;
    private static final String CANCELLED = "99*99=";
    private static final int INTERRUPT_AT = 13;
    private static final String[] KEYS = {"12+34=", "t30=", "c60=", "5-17=", "3-5=", "12*23=",
            "17/5=", "r20=", "12s=", "8/0=", "t91=", "99*99=", "99/1=", "97/9=", "99s=", "r99=",
            "0*99=", "0/1=", "98-99=", "c90=", "t90=", "05/6="};
    private static final String[] SHOWN = {"12|34", "sin|30", "cos|60", " 5|17", " 3| 5", "12|23",
            "17| 5", "  |20", "12|  ", " 8| 0", "sin|91", "99|99", "99| 1", "97| 9", "99|  ", "  |99",
            " 0|99", " 0| 1", "98|99", "cos|90", "sin|90", "05| 6"};
    private static final String[] EXPECTED = {"46", "0.50", "0.50", "-12", "-2", "276",
            "03:02", "04:04", "144", "E", "E", "9801", "99:00", "10:07", "9801", "09:18",
            "0", "00:00", "-1", "0.00", "1.00", "00:05"};
    private static final int KEYPAD_PHOTO = 300;
    private final FieldVisit visit;
    private final MinecraftServer server;
    private final ArithmeticPanel panel;
    private final boolean reviewing;
    private final boolean preview;
    private final boolean quick;
    private final boolean rapid;
    private final Map<Character, Integer> release = new HashMap<>();
    private volatile int installed;
    private volatile int photo;
    private int test;
    private int index;
    private int next = FIRST;
    private int pressedAt;
    private int readyAt;
    private boolean running;
    private boolean interrupt;
    private long pressedTime;
    private volatile int stopAt;

    /** 试玩副本保留第一道算式，重开检查会从这个答案继续验证 */
    CalculatorTrial(MinecraftServer server, String plan, boolean reviewing) {
        this.server = server;
        this.reviewing = reviewing;
        preview = plan.startsWith("CalculatorPreview");
        quick = plan.contains("Quick");
        rapid = plan.contains("Fast");
        interrupt = plan.contains("Cancel");
        if (plan.contains("Sine")) {
            test = 1;
        } else if (plan.contains("Remainder")) {
            test = KEYS.length - 1;
        }
        visit = new FieldVisit(server, false);
        panel = new ArithmeticPanel(visit.level, ORIGIN, Rotation.NONE);
        EditionTrial.check(visit);
    }

    /** 通过原有教学站入口生成方块，之后所有计算都由游戏中的信号触发 */
    @Override
    public boolean advance(int tick) {
        if (tick == 18 && !reviewing) {
            visit.command("function sapphirelogic:resonance/computer");
        }
        if (installed == 0) {
            var storage = server.getCommandStorage().get(Identifier.parse("sapphirelogic:tide_computer"));
            if (storage.getBooleanOr("ready", false) && visit.player.level() == visit.level) {
                installed = tick;
            } else if (tick > 560) {
                throw new IllegalStateException("教学主板放置超时");
            }
            return false;
        }
        int age = tick - installed;
        if (age == 72) {
            inspect();
            visit.command("tp @s 256.5 249 40.5 180 27");
        }
        if (age == 88) {
            visit.command("tp @s 256.5 254 42.5 180 42");
        }
        if (age == 102) {
            visit.command("tp @s 256.5 248 36.5 180 17");
        }
        if (age == 135) {
            overview();
        }
        if (age == 178 && reviewing) {
            verify();
            test = 0;
            index = -1;
        }
        if (stopAt > 0) {
            // 等结果稳定再看按键，避免生成大型机架时来不及记录第一组镜头
            if (preview && age == stopAt - 54) {
                // 镜头放在两根支柱之前，平视和俯视各拍一张，让最下面的函数键完整入画
                visit.command("gamemode spectator");
                visit.command("tp @s 256.5 249.8 41.95 180 36");
            }
            if (preview && age == stopAt - 33) {
                visit.command("tp @s 256.5 251.5 41.95 180 44");
            }
            if (preview && age == stopAt - 14) {
                overview();
                visit.command("gamemode creative");
            }
            if (age >= stopAt) {
                inspect();
                return visit.report();
            }
            return false;
        }
        if (age >= next) {
            run(age);
        }
        return false;
    }

    /** 清零后按顺序输入，读数要等门和四刻余亮都稳定下来 */
    private void run(int age) {
        if (index < 0) {
            panel.press(visit, 'C');
            next = age + 42;
            index = 0;
            return;
        }
        String keys = KEYS[test];
        if (interrupt) {
            keys = CANCELLED;
        }
        if (index < keys.length()) {
            char key = keys.charAt(index);
            System.out.println("CALCULATOR key=" + key + " before=" + panel.operands());
            panel.press(visit, key);
            release.put(key, age + REPEAT);
            index = index + 1;
            pressedAt = age;
            next = age + GAP;
            if (key == '=') {
                pressedTime = System.nanoTime();
                running = false;
                readyAt = 0;
                next = age + 1;
            } else if (rapid && index < keys.length()) {
                char following = keys.charAt(index);
                next = Math.max(age + FAST_GAP, release.getOrDefault(following, 0));
            }
            return;
        }
        int elapsed = age - pressedAt;
        if (interrupt && elapsed == INTERRUPT_AT) {
            visit.expect(panel.busy() && running, "按清零前乘法尚未开始");
            panel.press(visit, 'C');
            System.out.println("CALCULATOR CANCEL " + keys + " ticks=" + elapsed);
            interrupt = false;
            index = 0;
            next = age + REPEAT;
            return;
        }
        if (elapsed == READ_BACK) {
            overview();
        }
        // 从实际按下等号的下一刻开始读灯，第一次熄灭就必须能读到正确答案
        if (readyAt == 0) {
            if (panel.busy()) {
                running = true;
            } else if (running) {
                readyAt = elapsed;
                long millis = (System.nanoTime() - pressedTime) / 1_000_000;
                System.out.println("CALCULATOR TIME " + keys + " ticks=" + elapsed + " millis=" + millis);
                verify();
            }
            if (readyAt == 0 && elapsed >= ArithmeticPanel.MAX_WAIT) {
                throw new IllegalStateException("工作灯超时或没有亮起 " + KEYS[test]);
            }
            return;
        }
        if (elapsed < readyAt + READ_BACK) {
            return;
        }
        visit.expect(!panel.busy(), "停机后工作灯再次亮起");
        verify();
        photo = 100 + test;
        if (test == KEYS.length - 1 || quick || preview) {
            if (preview) {
                var inventory = visit.player.getInventory();
                inventory.add(WorkbenchMenu.stack("handbook", 1));
                inventory.add(WorkbenchMenu.stack("sapphire_dust", 16));
                inventory.add(WorkbenchMenu.stack("insulating_cover", 8));
                visit.player.inventoryMenu.broadcastChanges();
                visit.command("time of sapphirelogic:resonance set 3000");
                visit.command("weather clear");
            }
            stopAt = age + 75;
        } else {
            test = test + 1;
            index = -1;
            next = age + 29;
        }
    }

    /** 核对屏幕的上排和下排，不能仅检查内部寄存器 */
    private void verify() {
        String input = panel.operands();
        String output = panel.display();
        System.out.println("CALCULATOR " + KEYS[test] + " operands=" + input + " result=" + output);
        if (KEYS[test].startsWith("t")) {
            visit.expect(panel.tallLetter(), "正弦的 n 字形不符");
        }
        visit.expect(SHOWN[test].equals(input), "算式灯错误 " + input);
        visit.expect(EXPECTED[test].equals(output), "结果灯错误 " + output);
    }

    /** 在第一道算式前和全部操作结束后核对实际电路 */
    private void inspect() {
        visit.expect(panel.hardware() == 0, "实体机架状态错误");
    }

    /** 从按键台后方俯看实体按钮和两排灯 */
    private void overview() {
        visit.command("tp @s 256.5 254 43.5 180 8");
    }

    /** 记录落点、近距离按钮和各组运算结果 */
    @Override
    public int photo(int tick, int previous) {
        if (installed == 0) {
            return 0;
        }
        int age = tick - installed;
        for (int moment : VIEWS) {
            if (age >= moment && age < moment + 8 && previous < moment) {
                return moment;
            }
        }
        if (preview && stopAt > 0) {
            if (age >= stopAt - 41 && previous < KEYPAD_PHOTO) {
                return KEYPAD_PHOTO;
            }
            if (age >= stopAt - 20 && previous < KEYPAD_PHOTO + 1) {
                return KEYPAD_PHOTO + 1;
            }
        }
        if (photo > 0 && previous < photo + 100) {
            return photo + 100;
        }
        return 0;
    }
}
