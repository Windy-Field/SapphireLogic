package dev.sapphirelogic.content.logic;

import dev.sapphirelogic.tools.logic.BinaryGate;

/** 与门只在两个输入都接通时输出 1 */
public final class AndGate implements BinaryGate {
    /** 两个输入分别使用布尔值表示开关状态 */
    @Override
    public boolean evaluate(boolean left, boolean right) {
        return left && right;
    }
}
