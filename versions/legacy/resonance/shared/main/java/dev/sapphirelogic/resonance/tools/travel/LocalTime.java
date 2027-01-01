package dev.sapphirelogic.resonance.tools.travel;

/** 只有谐振界的附属世界信息会收到独立时钟 */
public interface LocalTime {
    /** 在服务器加载本世界时关联存档中的时间 */
    void sapphirelogicBind(ValleyClock clock);
}
