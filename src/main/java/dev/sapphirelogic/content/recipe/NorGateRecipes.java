package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.content.logic.NorGate;
import dev.sapphirelogic.tools.logic.GatePlan;

/** 或非门的装配配方，用量由底板的输入数量决定 */
public final class NorGateRecipes {
    /** 按 A、B、Y 的顺序填写三个拉杆的位置 */
    public static GatePlan assembly() {
        return new GatePlan("nor_gate", new NorGate(), "011");
    }
}
