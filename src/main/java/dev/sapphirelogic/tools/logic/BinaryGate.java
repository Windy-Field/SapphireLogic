package dev.sapphirelogic.tools.logic;

/** 双输入门只需要定义左右两路信号如何组合 */
public interface BinaryGate extends GateLogic {
    /** 返回两侧输入触点的数量 */
    @Override
    default int inputCount() {
        return 2;
    }

    /** 把统一的输入列表转换成便于阅读的左右信号 */
    @Override
    default boolean evaluate(boolean[] inputs) {
        return evaluate(inputs[0], inputs[1]);
    }

    /** 根据左右两路输入返回输出值 */
    boolean evaluate(boolean left, boolean right);
}
