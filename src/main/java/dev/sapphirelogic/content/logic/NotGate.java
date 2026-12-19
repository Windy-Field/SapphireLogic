package dev.sapphirelogic.content.logic;

import dev.sapphirelogic.tools.logic.GateLogic;

/** 非门将后方的输入取反 */
public final class NotGate implements GateLogic {
    /** 只需要后方的一个输入触点 */
    @Override
    public int inputCount() {
        return 1;
    }

    /** 输入为 0 时点亮输出，输入为 1 时熄灭 */
    @Override
    public boolean evaluate(boolean[] inputs) {
        return !inputs[0];
    }
}
