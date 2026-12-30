package dev.sapphirelogic.resonance.tools.creature;

/** 允许不同家族的生物向渲染器提供发亮的花纹 */
public interface Markings {
    /** 读取已同步的花纹状态 */
    boolean isBright();
}
