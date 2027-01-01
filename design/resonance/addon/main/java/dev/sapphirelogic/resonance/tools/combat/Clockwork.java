package dev.sapphirelogic.resonance.tools.combat;

/** 服务端决定动作，渲染器只读当前阶段 */
public interface Clockwork {
    /** 机关守卫只使用各自需要的动作，休眠时都停在原地 */
    enum Phase {
        SLEEP, WAKE, CIRCUIT, CHARGE, AIM, OPEN, STALLED, TARGET, RUSH, RECOVER, SLAM, EVADE, DEFEAT, SIDESTEP,
        CALL, RECEIVE, APPROACH, DODGE, DISTRESS, REPLY, RESCUED
    }

    /** 返回当前同步给客户端的动作 */
    Phase phase();

    /** 当前动作已经播放的游戏刻数 */
    int poseTicks();
}
