package dev.sapphirelogic.tools.handbook;

/** 每次打开一页都得到一条独立时间线，手动操作不会影响别页 */
final class Playback {
    final Lesson lesson;
    int step;
    int tick;
    int elapsed;
    int custom = -1;
    boolean playing;
    boolean ended;
    float turn;
    float tilt;

    /** 暂停时直接显示方块落稳后的画面，不让物品悬在半空 */
    Playback(Lesson lesson, int first, boolean play) {
        this.lesson = lesson;
        seek(first);
        playing = play;
        if (!play) {
            tick = Math.min(Demo.ARRIVAL, lesson.duration - 1);
            elapsed = tick;
        }
    }

    /** 到最后一步后停留在成品状态，不自动翻书 */
    void advance() {
        if (!playing) {
            return;
        }
        tick = tick + 1;
        elapsed = elapsed + 1;
        if (tick < lesson.duration) {
            return;
        }
        if (custom >= 0) {
            // 播放手动打出的纸带或自选的电路，不覆盖玩家刚改过的数值
            tick = 0;
        } else if (step + 1 < lesson.steps) {
            seek(step + 1);
        } else {
            ended = true;
            playing = false;
        }
    }

    /** 暂停后保留当前步骤，最后一步和手动试验都可以重新播放 */
    void toggle() {
        if (ended) {
            seek(0);
            elapsed = 0;
            playing = true;
        } else {
            playing = !playing;
        }
    }

    /** 手动翻到指定步骤后停住，留出观察时间 */
    void inspect(int selected) {
        seek(selected);
        tick = lesson.duration / 2;
        elapsed = step * lesson.duration + tick;
        playing = false;
    }

    /** 只改变书中的开关或材料，不向服务器发送操作 */
    void change(int value) {
        custom = value;
        if (tick < Demo.ARRIVAL) {
            tick = Demo.ARRIVAL;
        }
        ended = false;
        playing = false;
    }

    /** 新的一步总从演示的预设状态开始 */
    private void seek(int target) {
        step = Math.max(0, Math.min(lesson.steps - 1, target));
        tick = 0;
        custom = -1;
        ended = false;
    }
}
