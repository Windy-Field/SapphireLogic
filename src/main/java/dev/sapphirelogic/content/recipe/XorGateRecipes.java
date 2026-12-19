package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.logic.XorGate;
import dev.sapphirelogic.tools.logic.GatePlan;

/** 异或门的装配配方，用量由底板的输入数量决定 */
public final class XorGateRecipes {
    /** 按 A、B、Y 的顺序填写三个拉杆的位置 */
    public static GatePlan assembly() {
        return new GatePlan("xor_gate", new XorGate(), "100");
    }
}
