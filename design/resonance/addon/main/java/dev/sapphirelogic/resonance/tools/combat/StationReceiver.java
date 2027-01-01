package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.server.level.ServerLevel;

import java.util.EnumSet;

/** 从新按下的报台开始接收一封信，八拍的实际电平决定是否开甲 */
public final class StationReceiver {
    private static final int START_LIMIT = 25;
    private static final int SAMPLE_OFFSET = StationSignal.UNIT / 2;
    private final EnumSet<StationSignal> held = EnumSet.noneOf(StationSignal.class);
    private StationSignal input = StationSignal.SILENT;
    private int elapsed;
    private int word;
    private int idle;
    private boolean mixed;
    private int previousHead;
    private boolean previous;
    private boolean readingTape;

    /** 进入新一轮时记下三个按钮和独立读带机的状态，提前压住的按钮不会代答 */
    public void reset(ServerLevel level, StationLayout deck) {
        held.clear();
        for (StationSignal station : StationSignal.CALLS) {
            if (deck.pressed(level, station)) {
                held.add(station);
            }
        }
        previousHead = deck.readerHead(level);
        previous = deck.readerPowered(level);
        readingTape = false;
        input = StationSignal.SILENT;
        elapsed = 0;
        word = 0;
        idle = 0;
        mixed = false;
    }

    /** 时限内只认第一封回电，同一刻操作两座报台也会记为冲突 */
    public boolean start(ServerLevel level, StationLayout deck) {
        for (StationSignal station : StationSignal.CALLS) {
            if (!deck.pressed(level, station)) {
                held.remove(station);
            } else if (held.add(station)) {
                input = station;
            }
        }
        mixed = held.size() > 1;
        return input != StationSignal.SILENT;
    }

    /** 等第一拍到达再从每拍中央采样，线路缺失也不会无期限等待 */
    public boolean read(ServerLevel level, StationLayout deck) {
        for (StationSignal other : StationSignal.CALLS) {
            if (other != input && (deck.pressed(level, other) || deck.powered(level, other))) {
                mixed = true;
            }
        }
        boolean high = deck.powered(level, input);
        if (elapsed == 0 && !high) {
            idle = idle + 1;
            return idle >= START_LIMIT;
        }
        sample(high);
        return elapsed >= StationSignal.FRAME;
    }

    /** 混合信号或缺失一拍都不能开甲 */
    public StationSignal received() {
        if (mixed) {
            return StationSignal.SILENT;
        }
        return StationSignal.fromWord(word);
    }

    /** 报务员只向真正发声的喇叭转身 */
    public StationSignal speaker() {
        return input;
    }

    /** 紧急回执只看值班室的线路，允许玩家停机、改孔后再发 */
    public boolean rescue(ServerLevel level, StationLayout deck) {
        int head = deck.readerHead(level);
        boolean high = deck.readerPowered(level);
        // R 带的首尾都通电，只看上升沿会错过换圈，也可能把两次播放拼成一封回执
        if (head == 0 && high && (previousHead != 0 || !previous)) {
            readingTape = true;
            elapsed = 0;
            word = 0;
        }
        previousHead = head;
        previous = high;
        if (!readingTape) {
            return false;
        }
        if (elapsed % StationSignal.UNIT == SAMPLE_OFFSET && head != elapsed / StationSignal.UNIT) {
            readingTape = false;
            return false;
        }
        sample(high);
        if (elapsed < StationSignal.FRAME) {
            return false;
        }
        elapsed = 0;
        readingTape = false;
        return word == StationSignal.R.pattern();
    }

    /** 从左到右把八个采样点写成一个字节 */
    private void sample(boolean high) {
        if (elapsed % StationSignal.UNIT == SAMPLE_OFFSET) {
            word = word << 1;
            if (high) {
                word = word | 1;
            }
        }
        elapsed = elapsed + 1;
    }
}
