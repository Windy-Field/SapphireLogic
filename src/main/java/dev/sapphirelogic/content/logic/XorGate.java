package dev.sapphirelogic.content.logic;

import dev.sapphirelogic.tools.logic.BinaryGate;

/** 异或门两个输入不同时输出 1 */
public final class XorGate implements BinaryGate {
    /** 分别读取左侧和右侧触点 */
    @Override
    public boolean evaluate(boolean left, boolean right) {
        return left != right;
    }
}
