package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.combat.StationSignal;

/** 按连续一百零四刻的真实电平核对每个点划，避免只在采样时刻刚好读对 */
final class StationWave {
    static final int RECORD = 104;

    /** 每个亮拍要持续十刻，连续的四个亮拍之间不得有断点 */
    static void verify(FieldVisit visit, StationSignal station, String recorded) {
        int start = recorded.indexOf('1');
        if (start < 0 || start + StationSignal.FRAME > recorded.length()) {
            visit.expect(false, "未收到完整的八拍 " + station + " " + recorded);
            return;
        }
        StringBuilder expected = new StringBuilder();
        for (int time = 0; time < StationSignal.FRAME; time = time + 1) {
            if (station.lit(time / StationSignal.UNIT)) {
                expected.append('1');
            } else {
                expected.append('0');
            }
        }
        String signal = recorded.substring(start, start + StationSignal.FRAME);
        visit.expect(signal.contentEquals(expected), "点划时长有误 " + station + " " + signal);
        visit.expect(recorded.lastIndexOf('1') == start + StationSignal.FRAME - 1, "末拍持续过长 " + station);
    }
}
