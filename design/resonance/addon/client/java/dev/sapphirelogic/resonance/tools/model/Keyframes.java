package dev.sapphirelogic.resonance.tools.model;

/** 手册和实机共用的关节计时，区间以外保持首尾姿势 */
public final class Keyframes {
    /** 缓慢起步，快到目标角度时减速，适合转动重甲和摆臂 */
    public static float ease(float time, float start, float end) {
        float part = Math.clamp((time - start) / (end - start), 0, 1);
        return part * part * (3 - 2 * part);
    }

    /** 从静止起落，在碰地前保留速度，避免重物悬在半空 */
    public static float fall(float time, int start, int end) {
        float part = Math.clamp((time - start) / (end - start), 0, 1);
        return part * part;
    }
}
