package dev.sapphirelogic.tools.machine;

import net.minecraft.world.inventory.SimpleContainerData;

/** 管理读头、播放速度和电平。界面只读取这些值，计时由服务端负责 */
public final class Transport extends SimpleContainerData {
    public static final int HEAD = 0;
    public static final int MODE = 1;
    public static final int SPEED = 2;
    public static final int FIELDS = 3;
    public static final int STOPPED = 0;
    public static final int PLAYING = 1;
    public static final int STEP = 2;
    private static final int[] PERIODS = {5, 10, 20, 40};
    public static final int DEFAULT_SPEED = 1;
    private int elapsed;

    /** 新机器每半秒读一拍，停在纸带左端 */
    public Transport() {
        super(FIELDS);
        set(SPEED, DEFAULT_SPEED);
    }

    /** 停机或取出纸带时清空输出，下次从第一拍起读 */
    public void stop() {
        set(HEAD, 0);
        set(MODE, STOPPED);
        elapsed = 0;
    }

    /** 从当前拍开始循环播放 */
    public void play() {
        set(MODE, PLAYING);
        elapsed = 0;
    }

    /** 第一次单步读取首拍，再次单步前进一拍，保持该拍的输出 */
    public void step() {
        if (get(MODE) != STOPPED) {
            advance();
        }
        set(MODE, STEP);
        elapsed = 0;
    }

    /** 切换一拍所占的游戏刻数，并重新计算本拍时间 */
    public void changeSpeed() {
        set(SPEED, (get(SPEED) + 1) % PERIODS.length);
        elapsed = 0;
    }

    /** 检查是否需要前进并刷新世界中的机器外观 */
    public boolean tick() {
        if (get(MODE) != PLAYING) {
            return false;
        }
        elapsed = elapsed + 1;
        if (elapsed < period(get(SPEED))) {
            return false;
        }
        elapsed = 0;
        advance();
        return true;
    }

    /** 按档位返回每拍时长 */
    public static int period(int speed) {
        return PERIODS[speed];
    }

    /** 用同一套边界恢复各版本的读头、播放状态和这一拍已用的刻数 */
    public void restore(int head, int mode, int speed, int ticks) {
        set(HEAD, Math.max(0, Math.min(head, TapeCode.LENGTH - 1)));
        set(MODE, Math.max(STOPPED, Math.min(mode, STEP)));
        set(SPEED, Math.max(0, Math.min(speed, PERIODS.length - 1)));
        elapsed = Math.max(0, Math.min(ticks, period(get(SPEED)) - 1));
    }

    /** 存档保留当前进度，重进世界后无需从头等待 */
    public int elapsed() {
        return elapsed;
    }

    /** 最后一拍的下一格回到左端 */
    private void advance() {
        set(HEAD, (get(HEAD) + 1) % TapeCode.LENGTH);
    }
}
