package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.logic.OrGate;
import dev.sapphirelogic.tools.logic.GatePlan;

/** 或门的装配配方，用量由底板的输入数量决定 */
public final class OrGateRecipes {
    /** 按 A、B、Y 的顺序填写三个拉杆的位置 */
    public static GatePlan assembly() {
        return new GatePlan("or_gate", new OrGate(), "010");
    }
}
