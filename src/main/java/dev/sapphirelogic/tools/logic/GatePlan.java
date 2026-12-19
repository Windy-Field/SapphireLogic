package dev.sapphirelogic.tools.logic;

import dev.sapphirelogic.tools.workbench.WorkbenchPlan;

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
        super(result);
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

    /** 编码必须写满三位，避免漏写前面的零 */
    private static int parseCode(String switches) {
        if (!switches.matches("[01]{3}")) {
            throw new IllegalArgumentException("请按 A、B、Y 的顺序填三个 0 或 1");
        }
        return Integer.parseInt(switches, 2);
    }
}
