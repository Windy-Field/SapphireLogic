"""检查每一刻的信号保真，包含上升沿、短脉冲、锁存器及真实遮挡"""
from checks import shift, inverse


def signal_errors(run):
    """直接比较完整波形，不能让漏脉冲和重复脉冲在计数中相互抵消"""
    errors = {}
    for case in ("line", "release_first", "sample_first", "gap_0", "gap_1", "gap_2", "gap_5"):
        wrong = 0
        for traces in run.boards[case].values():
            expected = shift(traces["source"], 2)
            if traces["output"] != expected or traces["second"] != expected:
                wrong = wrong + 1
        errors[case] = wrong
    for case in ("split_1", "split_-1"):
        wrong = 0
        for traces in run.boards[case].values():
            if "1" in traces["gate"] or "1" in traces["output"]:
                wrong = wrong + 1
        errors[case] = wrong
    for case in run.boards:
        if case.startswith("edge_") or case.startswith("layout_edge_"):
            width = 1
            if case.endswith("_3"):
                width = 3
            errors[case] = edge_errors(run.boards[case], width)
    return errors


def edge_errors(circuits, width):
    """三次开关都应产生完整的单次输出，脉宽由反相支路的门数决定"""
    count = 0
    for traces in circuits.values():
        reference = ["0"] * len(traces["source"])
        for start in (3, 19, 35):
            reference[start:start + width] = ["1"] * width
        expected = "".join(reference)
        if traces["gate"] != expected or traces["output"] != expected:
            count = count + 1
    return count


def latch_errors(run):
    """检查两种极性锁存器。禁态解除时不指定哪只门胜出，但不能自激，且必须能重新置位"""
    errors = {}
    for case in ("latch", "nand_latch", "latch_invalid", "nand_latch_invalid"):
        wrong = 0
        for traces in run.boards[case].values():
            q = traces["q"]
            other = traces["other"]
            if case.startswith("nand"):
                q = inverse(q)
                other = inverse(other)
            valid = q[8:15] == "1" * 7 and q[20:24] == "0000"
            if case.endswith("invalid"):
                valid = valid and len(set(q[33:42])) == 1 and len(set(other[33:42])) == 1
            else:
                valid = valid and q[26:34] == "1" * 8 and other[26:34] == "0" * 8
                valid = valid and q[36:44] == "0" * 8 and other[36:44] == "1" * 8
            if not valid or q[50:] != "1111111" or other[50:] != "0000000":
                wrong = wrong + 1
        errors[case] = wrong
    return errors


def route_errors(run):
    """检查拆线、误转到竖直方向和正确补回三个阶段的稳定输出"""
    wrong = 0
    for traces in run.boards["post_gap"].values():
        output = traces["output"]
        connected = output[3:11] == "1" * 8
        blocked = output[13:18] == "0" * 5
        restored = output[20:30] == "1" * 10
        off = output[32:] == "0" * 5
        if not (connected and blocked and restored and off):
            wrong = wrong + 1
    return wrong
