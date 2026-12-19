package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.logic.NotGate;
import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.logic.GatePrograms;

/** 非门的装配配方，用量由底板的输入数量决定 */
public final class NotGateRecipes {
    /** 非门通过装配台的独立按钮选择 */
    public static GatePlan assembly() {
        return new GatePlan("not_gate", new NotGate(), GatePrograms.INVERTER);
    }
}
