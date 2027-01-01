package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.tools.machine.TapeCode;

import java.util.List;

/** 报台把长划调到四拍，使三个三符号呼号正好占满八格。求救仍用标准三拍长划 */
public enum StationSignal {
    SILENT("", 0),
    D("-..", 0b11110101),
    R(".-.", 0b10111101),
    U("..-", 0b10101111),
    SOS("...---...", 0b10101011101110111010101);

    public static final List<StationSignal> CALLS = List.of(D, R, U);

    public static final int UNIT = 10;
    public static final int SOS_UNIT = 6;
    private static final int WORD_GAP = 7;
    public static final int FRAME = UNIT * TapeCode.LENGTH;
    private final String marks;
    private final int pattern;

    /** 点划决定齐射顺序，二进制位决定灯光、声音与实物收报 */
    StationSignal(String marks, int pattern) {
        this.marks = marks;
        this.pattern = pattern;
    }

    /** 传给机身和收发报台的真实电平顺序 */
    public int pattern() {
        return pattern;
    }

    /** 普通呼号保留八拍，完整求救用一个连续的九元素符号 */
    public int units() {
        if (this == SOS) {
            return 23;
        }
        return TapeCode.LENGTH;
    }

    /** 三座报台和读带机每拍十刻，紧急发报用六刻短点和十八刻长划 */
    public int unitTicks() {
        if (this == SOS) {
            return SOS_UNIT;
        }
        return UNIT;
    }

    /** 求救信号之间留七拍停顿，机身、前后眼灯和机械音同时从头开始 */
    public int cycle() {
        return (units() + WORD_GAP) * unitTicks();
    }

    /** 每一组爆破弹对应本封电报的下一个符号，打完后再从头读 */
    public boolean dashAt(int index) {
        if (marks.isEmpty()) {
            return false;
        }
        int position = index % marks.length();
        return marks.charAt(position) == '-';
    }

    /** 按第一拍在最高位的顺序读取一拍 */
    public boolean lit(int unit) {
        if (unit < 0 || unit >= units()) {
            return false;
        }
        int shift = units() - 1 - unit;
        return (pattern & (1 << shift)) != 0;
    }

    /** 一封普通回报只允许来自一座站，两个喇叭同时通电视为冲突 */
    public static StationSignal fromWord(int word) {
        for (StationSignal call : CALLS) {
            if (word == call.pattern) {
                return call;
            }
        }
        return SILENT;
    }
}
