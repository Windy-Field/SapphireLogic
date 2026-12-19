package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.logic.AndGate;
import dev.sapphirelogic.tools.logic.GatePlan;

/** 与门的装配配方，用量由底板的输入数量决定 */
public final class AndGateRecipes {
    /** 按 A、B、Y 的顺序填写三个拉杆的位置 */
    public static GatePlan assembly() {
        return new GatePlan("and_gate", new AndGate(), "000");
    }
}
