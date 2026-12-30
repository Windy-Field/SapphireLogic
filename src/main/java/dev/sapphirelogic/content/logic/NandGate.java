package dev.sapphirelogic.content.logic;

import dev.sapphirelogic.tools.logic.BinaryGate;

/** 与非门两个输入都为 1 时才输出 0 */
public final class NandGate implements BinaryGate {
    /** 低电平能让另一只与非门保持开启 */
    @Override
    public boolean inhibits(boolean output) {
        return !output;
    }

    /** 分别读取左侧和右侧触点 */
    @Override
    public boolean evaluate(boolean left, boolean right) {
        return !(left && right);
    }
}
