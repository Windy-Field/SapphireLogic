package dev.sapphirelogic.tools.logic;

import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import dev.sapphirelogic.tools.workbench.SignalTable;

import java.util.List;

/** 选门编码只决定制作哪种门，放置后的行为由运算类决定 */
public final class GatePlan extends WorkbenchPlan {
    private static final int DUST = 2;
    private static final int WIRE = 1;
    public final GateLogic logic;
    public final int selection;

    /** 双输入门在配方中直接填写 A、B、Y 三个拉杆的状态 */
    public GatePlan(String result, GateLogic logic, String switches) {
        this(result, logic, parseCode(switches));
    }

    /** 非门使用独立编号 */
    public GatePlan(String result, GateLogic logic, int selection) {
        super(result, truthTable(logic));
        this.logic = logic;
        this.selection = selection;
        int inputs = logic.inputCount();
        if (selection < 0 || selection > GatePrograms.INVERTER) {
            throw new IllegalArgumentException(result + " 的选门编码超出范围");
        }
        int expected = 2;
        if (selection == GatePrograms.INVERTER) {
            expected = 1;
        }
        if (inputs != expected) {
            throw new IllegalArgumentException(result + " 的输入数量与底板不符");
        }
        require("sapphire_dust", DUST);
        require("copper_wire", WIRE);
        require("sapphire_contact", inputs + 1);
    }

    /** 拉杆组合只用来选门，真值表逐行调用实际方块使用的逻辑 */
    private static SignalTable truthTable(GateLogic logic) {
        if (logic.inputCount() == 1) {
            SignalTable table = new SignalTable(List.of("A", "Y"));
            for (int row = 0; row < 2; row = row + 1) {
                boolean input = row == 1;
                boolean output = logic.evaluate(new boolean[]{input});
                table.addRow(List.of(SignalTable.bit(input), SignalTable.bit(output)));
            }
            return table;
        }

        SignalTable table = new SignalTable(List.of("A", "B", "Y"));
        for (int row = 0; row < 4; row = row + 1) {
            boolean first = row >= 2;
            boolean second = row % 2 == 1;
            boolean output = logic.evaluate(new boolean[]{first, second});
            table.addRow(List.of(SignalTable.bit(first), SignalTable.bit(second), SignalTable.bit(output)));
        }
        return table;
    }

    /** 编码必须写满三位，避免漏写前面的零 */
    private static int parseCode(String switches) {
        if (!switches.matches("[01]{3}")) {
            throw new IllegalArgumentException("请按 A、B、Y 的顺序填三个 0 或 1");
        }
        return Integer.parseInt(switches, 2);
    }
}
