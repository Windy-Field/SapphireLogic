package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.logic.GateBlock;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.wire.CircuitProbe;
import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 只通过真实按键与灯位检验算式，验收程序不向任何逻辑门或存储单元写值 */
final class ArithmeticPanel extends SiteFrame {
    static final int MAX_WAIT = 80;
    private static final int STEP = 25;
    private static final int MANUAL_RUN = 300;
    private static final int AUTO_RUN = 660;
    private static final String[] ROWS = {"+789*", "-456/", "r123s", "tC0=c"};
    private static final String[] NUMBERS = {
            "abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg"
    };
    private static final int SCREEN = 10;
    // 由实物图纸独立核定，读入旧存档时也要逐格对照
    private static final int GATES = 1804;
    private static final int MEMORY_CELLS = 29;
    private static final int WIRES = 44082;
    private static final int CROSSINGS = 104;
    private static final int BUTTONS = 20;
    private static final int LAMPS = 203;
    private static final double COVER_HEIGHT = 0.125;
    private final ServerLevel level;

    /** 与自然结构使用同一个角点和朝向 */
    ArithmeticPanel(ServerLevel level, BlockPos origin, Rotation turn) {
        super(origin, turn);
        this.level = level;
    }

    /** 从安装位置反推按键，不调用额外的运算接口 */
    BlockPos button(char key) {
        for (int row = 0; row < ROWS.length; row = row + 1) {
            int column = ROWS[row].indexOf(key);
            if (column >= 0) {
                return at(2 * column - 4, -15 - row, 33 + 2 * row);
            }
        }
        throw new IllegalArgumentException("未知按钮 " + key);
    }

    /** 走到按钮前一层，确认玩家的视线能碰到这枚按钮后再执行右键 */
    void press(FieldVisit visit, char key) {
        BlockPos point = button(key);
        Direction facing = turn.rotate(Direction.SOUTH);
        BlockPos foot = point.relative(facing);
        double east = foot.getX() + 0.5;
        double south = foot.getZ() + 0.5;
        visit.command("tp @s " + east + " " + foot.getY() + " " + south + " 180 38");
        var player = visit.player;
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var state = level.getBlockState(point);
        if (!(state.getBlock() instanceof SapphireButton)) {
            throw new IllegalStateException("缺少按钮 " + key + " " + point + " " + state);
        }
        Vec3 eye = player.getEyePosition();
        Vec3 target = state.getShape(level, point).bounds().move(point).getCenter();
        var ray = new ClipContext(eye, target, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
        var hit = level.clip(ray);
        if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(point)) {
            throw new IllegalStateException("按键被挡住 " + key + " " + point + " " + hit.getBlockPos());
        }
        visit.expect(eye.distanceTo(hit.getLocation()) < 4.5, "按钮超出触及距离 " + key);
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        visit.expect(level.getBlockState(point).getValue(BlockStateProperties.POWERED), "按钮没按下 " + key);
    }

    /** 在旋转后的四座自然建筑中按原版蓝晶按钮，与上层程序同时运行 */
    int rotatedTest(int tick) {
        if (tick == 260) {
            return hardware();
        }
        if (tick == 595 || tick == 950) {
            pulse('C');
        }
        if (tick < AUTO_RUN) {
            return checkCalculation(tick - MANUAL_RUN, "67+99=", "67|99", "166");
        }
        return checkCalculation(tick - AUTO_RUN, "99*99=", "99|99", "9801");
    }

    /** 上层单步时检查加法，自动运行时检查乘法，每次都在等号后的同一刻读灯 */
    private int checkCalculation(int elapsed, String keys, String expectedInput, String expectedResult) {
        for (int index = 0; index < keys.length(); index = index + 1) {
            if (elapsed == index * STEP) {
                pulse(keys.charAt(index));
            }
        }
        int lastPress = (keys.length() - 1) * STEP;
        if (elapsed == lastPress + MAX_WAIT) {
            String value = display();
            System.out.println("ARITHMETIC NATURAL " + turn + " " + keys + value);
            if (busy() || !value.equals(expectedResult) || !operands().equals(expectedInput)) {
                return 1;
            }
        }
        return 0;
    }

    /** 和四位面板共用原版按键的按下和自动弹起逻辑 */
    private void pulse(char key) {
        BlockPos point = button(key);
        var state = level.getBlockState(point);
        if (!(state.getBlock() instanceof SapphireButton switchBlock)) {
            throw new IllegalStateException("按键缺失 " + key + " " + point);
        }
        switchBlock.press(state, level, point, null);
    }

    /** 核对两排数码管，左右两组由中间的两盏灯隔开 */
    String display() {
        String number = digit(-12, -22) + digit(-5, -22);
        if (lamp(0, -20) && lamp(0, -16)) {
            number = number + ":";
        }
        if (lamp(0, -22)) {
            number = number + ".";
        }
        number = number + digit(5, -22) + digit(12, -22);
        number = number.trim();
        boolean error = lamp(-21, -18) && lamp(21, -18);
        boolean equal = lamp(-18, -20) && lamp(-18, -16);
        if (error != number.equals("E") || equal == error) {
            return "?" + number;
        }
        return number;
    }

    /** 单独读取算式两端，确认连按的数字进入对应的十位和个位 */
    String operands() {
        String left = digit(-16, -11) + digit(-9, -11);
        if (left.equals("51") && lamp(-2, -11)) {
            left = "sin";
        }
        if (left.equals("Co")) {
            left = "cos";
        }
        return left + "|" + digit(9, -11) + digit(16, -11);
    }

    /** 逐格核对 n 的上横与两条竖笔，确认没有多亮中间一格 */
    boolean tallLetter() {
        for (int x = -4; x <= 4; x = x + 2) {
            for (int y = -11; y <= -3; y = y + 2) {
                boolean top = y == -5 && Math.abs(x) <= 2;
                boolean side = y < -5 && Math.abs(x) == 2;
                // 符号窗只在有笔画的位置装灯，永久留黑的位置是黑色混凝土
                var state = level.getBlockState(at(x, y, SCREEN));
                boolean active = state.getBlock() instanceof SapphireLamp && state.getValue(BlockStateProperties.LIT);
                if (active != (top || side)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 必须同时检查左右状态灯，任何一侧仍在工作都不能当作结束 */
    boolean busy() {
        return lamp(-21, -7) || lamp(21, -7);
    }

    /** 在稳定时检查机架的真实状态，避免寄存器附近出现分叉或缺失的器件 */
    int hardware() {
        CircuitProbe probe = new CircuitProbe(level);
        int gates = 0;
        int memory = 0;
        int wires = 0;
        int crossings = 0;
        int covered = 0;
        int buttons = 0;
        int lamps = 0;
        for (int x = -78; x <= 78; x = x + 1) {
            for (int z = -62; z <= 60; z = z + 1) {
                for (int y = -30; y <= -3; y = y + 1) {
                    BlockPos point = at(x, y, z);
                    var state = level.getBlockState(point);
                    var block = state.getBlock();
                    if (block instanceof GateBlock gate) {
                        gates = gates + 1;
                        probe.gate(point, state, gate);
                    } else if (block instanceof MemoryBoard) {
                        memory = memory + 1;
                    } else if (block instanceof SapphireWireBlock || block instanceof CrossingBlock) {
                        wires = wires + 1;
                        probe.wire(point, state);
                        boolean crossing = block instanceof CrossingBlock;
                        if (crossing) {
                            crossings = crossings + 1;
                        }
                        if (crossing || state.getValue(SapphireWireBlock.COVERED)) {
                            covered = covered + 1;
                            var shape = state.getCollisionShape(level, point);
                            if (shape.isEmpty() || shape.max(Direction.Axis.Y) != COVER_HEIGHT) {
                                throw new IllegalStateException("存档中的盖板高度不符 " + point);
                            }
                        }
                    } else if (block instanceof SapphireButton) {
                        buttons = buttons + 1;
                    } else if (block instanceof SapphireLamp) {
                        lamps = lamps + 1;
                    }
                }
            }
        }
        System.out.println("ARITHMETIC HARDWARE gates=" + gates + " memory=" + memory
                + " wires=" + wires + " buttons=" + buttons + " lamps=" + lamps + " errors=" + probe.mistakes());
        System.out.println("ARITHMETIC COVERS total=" + covered + " crossings=" + crossings);
        boolean board = gates == GATES && memory == MEMORY_CELLS && wires == WIRES;
        boolean panel = buttons == BUTTONS && lamps == LAMPS;
        if (!board || !panel || crossings != CROSSINGS || covered <= crossings) {
            return probe.mistakes() + 1;
        }
        return probe.mistakes();
    }

    /** 从每一笔的三盏灯读出七段编码，各笔自身也要亮灭一致 */
    private String digit(int x, int bottom) {
        StringBuilder code = new StringBuilder();
        for (int segment = 0; segment < 7; segment = segment + 1) {
            char name = (char) ('a' + segment);
            boolean lit = segment(x, bottom, name, 0);
            if (lit != segment(x, bottom, name, -1) || lit != segment(x, bottom, name, 1)) {
                return "?";
            }
            if (lit) {
                code.append(name);
            }
        }
        if (code.isEmpty()) {
            return " ";
        }
        if (code.toString().equals("g")) {
            return "-";
        }
        if (code.toString().equals("adefg")) {
            return "E";
        }
        if (code.toString().equals("adef")) {
            return "C";
        }
        if (code.toString().equals("cdeg")) {
            return "o";
        }
        for (int index = 0; index < NUMBERS.length; index = index + 1) {
            if (NUMBERS[index].contentEquals(code)) {
                return Integer.toString(index);
            }
        }
        return "[" + code + "]";
    }

    /** 竖笔上下两端比中间一盏向后退一格 */
    private boolean segment(int x, int y, char letter, int offset) {
        if (letter == 'a') {
            return lamp(x + offset, y + 8);
        }
        if (letter == 'g') {
            return lamp(x + offset, y + 4);
        }
        if (letter == 'd') {
            return lamp(x + offset, y);
        }
        int column = x - 2;
        if (letter == 'b' || letter == 'c') {
            column = x + 2;
        }
        int height = y + 2;
        if (letter == 'b' || letter == 'f') {
            height = y + 6;
        }
        return lit(at(column, height + offset, SCREEN - Math.abs(offset)));
    }

    /** 读取屏面上的一盏灯 */
    private boolean lamp(int x, int y) {
        return lit(at(x, y, SCREEN));
    }

    /** 结构破损时明确报出缺失的位置 */
    private boolean lit(BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SapphireLamp)) {
            throw new IllegalStateException("显示灯缺失 " + pos + " " + state);
        }
        return state.getValue(BlockStateProperties.LIT);
    }
}
