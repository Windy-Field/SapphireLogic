package dev.sapphirelogic.tools.logic;

/** 界面开关与世界中的触点共用同一组输入和运算规则 */
public interface GateLogic {
    /** 一个输入接在背面，两个输入分别接在左右两侧 */
    int inputCount();

    /** 按触点的排列顺序读取各路输入，返回正面输出 */
    boolean evaluate(boolean[] inputs);
}
