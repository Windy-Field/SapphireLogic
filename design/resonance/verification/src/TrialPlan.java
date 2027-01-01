package dev.sapphirelogic.resonance.check;

/** 同一个隔离客户端可以按任务选择验收方案，游戏渲染与结束流程只保留一份 */
interface TrialPlan {
    /** 传入本次试验的游戏刻，完成全部检查后返回真 */
    boolean advance(int tick);

    /** 返回需要记录的画面序号，零表示本帧无需保存 */
    int photo(int tick, int previous);

    /** 默认不连续录制，拍摄用例按时间给每段镜头编号 */
    default int film(int tick) {
        return 0;
    }
}
