package dev.sapphirelogic.content.logic;

import dev.sapphirelogic.tools.logic.BinaryGate;

/** 同或门两个输入相同时输出 1 */
public final class XnorGate implements BinaryGate {
    /** 分别读取左侧和右侧触点 */
    @Override
    public boolean evaluate(boolean left, boolean right) {
        return left == right;
    }
}
