package dev.sapphirelogic.tools.handbook;

/** 一页演示的代表物品、各步时长与场景绘制方法 */
public final class Lesson {
    private static final int STEP_TICKS = 64;
    final String icon;
    final int steps;
    final int duration;
    final Script script;

    /** 普通步骤默认停留三秒多，玩家可以暂停阅读 */
    public Lesson(String icon, int steps, Script script) {
        this(icon, steps, STEP_TICKS, script);
    }

    /** 纸带、脉冲等按实际节拍设置每步持续的游戏刻数 */
    public Lesson(String icon, int steps, int duration, Script script) {
        if (steps < 1 || duration < 1) {
            throw new IllegalArgumentException("手册演示时长无效 " + icon);
        }
        this.icon = icon;
        this.steps = steps;
        this.duration = duration;
        this.script = script;
    }

    /** 每帧从当前开关和步数搭建小场景 */
    public interface Script {
        /** 只操作传入的预览，不能改动世界或背包 */
        void build(Demo demo);
    }
}
