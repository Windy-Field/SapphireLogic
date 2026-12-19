package dev.sapphirelogic.content.logic;

import dev.sapphirelogic.tools.logic.BinaryGate;

/** 或门至少一个输入为 1 时输出 1 */
public final class OrGate implements BinaryGate {
    /** 分别读取左侧和右侧触点 */
    @Override
    public boolean evaluate(boolean left, boolean right) {
        return left || right;
    }
}
