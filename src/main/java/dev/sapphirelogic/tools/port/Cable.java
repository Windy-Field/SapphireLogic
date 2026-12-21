package dev.sapphirelogic.tools.port;

/** 线缆有明确的输出端和输入端，交叉及相邻都不会建立新连接 */
public final class Cable {
    public static final int RANGE = 32;
    public final Endpoint source;
    public final Endpoint target;
    public final boolean paid;

    /** 只有生存模式实际扣过的材料才会在拆线时返还 */
    public Cable(Endpoint source, Endpoint target, boolean paid) {
        this.source = source;
        this.target = target;
        this.paid = paid;
    }

    /** 允许玩家从任意一端开始接线 */
    public static String error(Endpoint first, Socket start, Endpoint last, Socket end) {
        if (start == null || end == null) {
            return "missing";
        }
        if (first.pos.equals(last.pos)) {
            return "same";
        }
        if (first.pos.distSqr(last.pos) > RANGE * RANGE) {
            return "far";
        }
        if (start.width != end.width) {
            return "width";
        }
        if (start.input == end.input) {
            return "direction";
        }
        return null;
    }
}
