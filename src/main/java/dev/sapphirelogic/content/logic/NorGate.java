package dev.sapphirelogic.content.logic;

import dev.sapphirelogic.tools.logic.BinaryGate;

/** 或非门两个输入都为 0 时输出 1 */
public final class NorGate implements BinaryGate {
    /** 高电平能让另一只或非门保持关闭 */
    @Override
    public boolean inhibits(boolean output) {
        return output;
    }

    /** 分别读取左侧和右侧触点 */
    @Override
    public boolean evaluate(boolean left, boolean right) {
        return !(left || right);
    }
}
