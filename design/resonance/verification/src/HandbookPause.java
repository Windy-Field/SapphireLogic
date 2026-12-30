package dev.sapphirelogic.resonance.check;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sapphirelogic.tools.handbook.HandbookScreen;
import net.minecraft.client.input.KeyEvent;

/** 从正在播放的第一页出发，验证暂停会跟随读者跨章节、翻页和查物品 */
final class HandbookPause {
    private static final int HOLD = 90;
    private final HandbookTrial trial;
    private int tick;
    private String pausedText;

    /** 鼠标位置与其他手册验收共用同一种换算 */
    HandbookPause(HandbookTrial trial) {
        this.trial = trial;
    }

    /** 每隔几刻操作一次，留出一帧重新排版，再检查新的按钮 */
    int next(HandbookScreen screen) {
        tick = tick + 1;
        if (tick == 5) {
            expect(screen, true);
            click(screen, 306, 14);
        } else if (tick == 10) {
            click(screen, 24, 82);
        } else if (tick == 15) {
            click(screen, 65, 82);
        } else if (tick == 20) {
            click(screen, 271, 224);
        } else if (tick == 25) {
            pausedText = screen.getNarrationMessage().getString();
            return 9001;
        } else if (tick == 25 + HOLD) {
            if (!screen.getNarrationMessage().getString().equals(pausedText)) {
                throw new IllegalStateException("暂停期间说明跨到了下一步");
            }
            return 9002;
        } else if (tick > 25 + HOLD) {
            return navigation(screen, tick - 25 - HOLD);
        }
        if (tick >= 5) {
            expect(screen, false);
        }
        return -1;
    }

    /** 先看转换前后的灯，再用翻页、滚轮、索引和快捷键分别切换 */
    private int navigation(HandbookScreen screen, int elapsed) {
        if (elapsed == 5) {
            click(screen, 349, 224);
        } else if (elapsed == 10) {
            return 9003;
        } else if (elapsed == 15) {
            click(screen, 423, 224);
        } else if (elapsed == 20) {
            return 9004;
        } else if (elapsed == 25) {
            click(screen, 438, 298);
        } else if (elapsed == 30) {
            screen.mouseScrolled(screen.width * 0.8, 100, 0, 1);
            // 不等待下一帧，模拟滚轮翻页后立刻点击物品索引
            click(screen, 123, 42);
        } else if (elapsed == 40) {
            click(screen, 24, 63);
        } else if (elapsed == 45) {
            screen.keyPressed(new KeyEvent(InputConstants.KEY_RIGHT, 0, 0, false));
        } else if (elapsed == 50) {
            screen.keyPressed(new KeyEvent(InputConstants.KEY_SPACE, 0, 0, false));
        } else if (elapsed == 55) {
            click(screen, 438, 298);
        } else if (elapsed == 60) {
            expect(screen, true);
            System.out.println("HANDBOOK PAUSE chapter page item scroll keyboard resume OK");
            return 0;
        }
        expect(screen, elapsed >= 50);
        return -1;
    }

    /** 点击实际显示的按钮，不能直接改手册内部的播放字段 */
    private void click(HandbookScreen screen, int x, int y) {
        if (!screen.mouseClicked(trial.pointer(screen, x, y), false)) {
            throw new IllegalStateException("没有点到手册按钮 " + x + ", " + y);
        }
    }

    /** 任何一次切换意外改变播放状态都要报告具体时间 */
    private void expect(HandbookScreen screen, boolean playing) {
        if (screen.isPlaying() != playing) {
            throw new IllegalStateException("手册播放状态不符合预期，操作刻 " + tick);
        }
    }
}
