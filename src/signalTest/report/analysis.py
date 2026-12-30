"""短脉冲、旋转、位置和预约顺序的对照。每次搭建作为一个样本，不把三次重复当成三个落点"""
from collections import Counter

from readings import DIRECTIONS
from integrity import signal_errors, latch_errors, route_errors
from checks import RISES, WIDTHS, verify_sources, verify_devices, verify_terrain, verify_binary

SHIFTS = {"repeat": (0, 0, 0), "reverse": (0, 0, 0), "east": (1, 0, 0),
          "south": (0, 0, 1), "up": (0, 1, 0), "origin": (-4, 0, -4)}
GAPS = ("gap_0", "gap_1", "gap_2", "gap_5")


def interval(wave, start, end):
    """统计指定观测窗口内亮了多少个完整采样刻"""
    return wave[start:end].count("1")


def count_output(run, case, probe, start, end):
    """按朝向统计窗口中至少出现过一次高电平的电路数"""
    result = []
    for front in DIRECTIONS:
        active = 0
        for key, traces in run.boards[case].items():
            if key[0] == front and "1" in traces[probe][start:end]:
                active = active + 1
        result.append(active)
    return result


def spatial(run):
    """逐一把平移后的电路配回原始坐标，同时区分是否跨越区块"""
    base = "layout_edge_base"
    results = {}
    for label, delta in SHIFTS.items():
        name = "layout_edge_" + label
        changed = 0
        interior = 0
        same_chunk = 0
        examples = []
        for key, signals in run.boards[base].items():
            front, pos = key
            x, y, z = pos
            moved = (x + delta[0], y + delta[1], z + delta[2])
            match = (front, moved)
            other = run.boards[name][match]
            run.check(signals["source"] == other["source"], name + " 输入不同", key)
            inside = run.chunks[base][key] == 1 and run.chunks[name][match] == 1
            if inside:
                inside = x // 16 == moved[0] // 16 and z // 16 == moved[2] // 16
            if inside:
                interior = interior + 1
            if signals["output"] != other["output"]:
                changed = changed + 1
                if inside:
                    same_chunk = same_chunk + 1
                    if not examples:
                        before = signals["output"].count("1")
                        after = other["output"].count("1")
                        examples.append([front, pos, moved, before, after])
        results[label] = {"changed": changed, "same": same_chunk, "inside": interior, "example": examples}
    return results


def order_agreement(run, case, pair, expected_first, start, offset, spacing=16):
    """核对队列次序与实测脉冲是否对应，单独记录无法比较的预约"""
    counts = Counter()
    for key, data in run.orders[case].items():
        wave = run.boards[case][key]["output"]
        for pulse in range(3):
            tick = start + spacing * pulse
            order = data[(pair, tick)]
            if order not in ("first", "second"):
                counts["unknown"] = counts["unknown"] + 1
                continue
            counts["known"] = counts["known"] + 1
            lit = wave[tick + offset] == "1"
            if lit == (order == expected_first):
                counts["match"] = counts["match"] + 1
    return dict(counts)


def split_agreement(run):
    """比较两路非门的复位预约与异或门的采样预约，判断异或门是否排在中间"""
    count = 0
    for key, records in run.orders["split_1"].items():
        left = records[("left_xor", 3)]
        right = records[("right_xor", 3)]
        values = run.boards["split_1"][key]
        run.check(values["left"] == values["right"], "等深两路刻末输入", key)
        if {left, right} == {"first", "second"} and values["output"][4] == "1":
            count = count + 1
    return count


def pulse_details(run):
    """记录每种输入宽度的传播结果和高一刻低一刻连续脉冲的数量"""
    line = {}
    for front in DIRECTIONS:
        counts = run.patterns("line", "output", front)
        widths = []
        for tick, width in zip(RISES, WIDTHS):
            passed = 0
            exact = 0
            for values, amount in counts.items():
                length = interval(values, tick + 1, tick + 3 + width)
                if length > 0:
                    passed = passed + amount
                if length == width:
                    exact = exact + amount
            widths.append([passed, exact])
        rapid = Counter()
        for values, amount in counts.items():
            ones = interval(values, 132, 152)
            rapid[ones] = rapid[ones] + amount
        line[front] = {"widths": widths, "rapid": dict(rapid)}
    return line


def stable(run):
    """用足够长的脉冲和取样窗口确认锁存、时钟、指示灯以及火把的正常行为"""
    clocks = 0
    holds = 0
    for key, values in run.boards["latch"].items():
        result = values["q"]
        if result[10:15] == "11111" and result[20:24] == "0000" and result[50:] == "1111111":
            holds = holds + 1
    for key, values in run.boards["ring"].items():
        starts = []
        wave = values["osc"]
        for tick in range(1, len(wave)):
            if wave[tick - 1:tick + 1] == "01":
                starts.append(tick)
        if starts == [3, 13, 23, 33, 55, 65] and wave[-5:] == "00000":
            clocks = clocks + 1
    return {"clock": clocks, "hold": holds,
            "short_latch": count_output(run, "latch", "q", 28, 33),
            "torch1": count_output(run, "torch_wall_false", "torch", 4, 5),
            "torch2": count_output(run, "torch_wall_false", "torch", 14, 15)}


def diagnose(run):
    """所有数字首先由每个版本自己的记录产生，不能以新版本代替旧版本"""
    verify_sources(run)
    verify_terrain(run)
    info = {"version": run.version, "total": run.count, "rows": run.rows, "samples": run.size,
            "orders": run.matched, "ticks": run.ticks, "binary": verify_binary(run),
            "devices": verify_devices(run), "placements": spatial(run), "pulse": pulse_details(run),
            "stable": stable(run), "xor_middle": split_agreement(run)}
    failures = signal_errors(run)
    failures.update(latch_errors(run))
    failures["post_gap"] = route_errors(run)
    info["integrity"] = failures
    info["samples_total"] = 0
    for case, records in run.boards.items():
        for traces in records.values():
            info["samples_total"] = info["samples_total"] + run.frames[case] * len(traces)
    results = {}
    ranks = {}
    for case in GAPS:
        results[case] = count_output(run, case, "output", 2, 10)
        widths = []
        for front in DIRECTIONS:
            correct = 0
            for key, traces in run.boards[case].items():
                if key[0] == front and interval(traces["output"], 50, 60) == 2:
                    correct = correct + 1
            widths.append(correct)
        results[case + "_wide"] = widths
        ranks[case] = order_agreement(run, case, "upstream_downstream", "second", 3, 1)
    for case in ("edge_1_1", "edge_-1_1", "edge_1_3", "edge_-1_3", "layout_edge_base"):
        results[case] = count_output(run, case, "output", 3, 10)
        if not case.endswith("_3"):
            ranks[case] = order_agreement(run, case, "and_inverter", "first", 2, 1)
    for case in ("release_first", "sample_first"):
        results[case] = count_output(run, case, "output", 3, 9)
        high = count_output(run, case, "first", 3, 4)
        sampled = []
        for amount in high:
            sampled.append(run.size - amount)
        results[case + "_first"] = sampled
    for case in ("split_1", "split_-1"):
        results[case] = count_output(run, case, "output", 2, 10)
    info["results"] = results
    info["ranks"] = ranks
    return info
