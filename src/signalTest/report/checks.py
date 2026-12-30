"""独立计算基准答案，和现场测得的波形逐格比较。竞争电路的结果另外统计"""
from itertools import product

BINARY = ("and", "nand", "or", "nor", "xor", "xnor")
RISES = (2, 12, 22, 32, 42, 52, 62, 74, 88, 103)
WIDTHS = (1, 2, 3, 4, 5, 6, 7, 8, 10, 20)


def bits(test):
    """将布尔值转成可直接拼接的一位波形"""
    if test:
        return "1"
    return "0"


def shift(wave, ticks):
    """从稳定的初始电平开始，把输入整体延迟指定的游戏刻"""
    return wave[0] * ticks + wave[:-ticks]


def inverse(wave):
    """逐位反相，模拟一个没有毛刺的理想非门"""
    return wave.translate(str.maketrans("01", "10"))


def standard_input():
    """生成给直线和等深支路使用的参考输入"""
    expected = ["0"] * 161
    for rise, width in zip(RISES, WIDTHS):
        for tick in range(rise, rise + width):
            expected[tick] = "1"
    for tick in range(132, 148, 2):
        expected[tick] = "1"
    return "".join(expected)


def gate_wave(kind, left, right):
    """分别依据与、或、异或及它们的反相结果生成理想的一刻输出"""
    levels = []
    for first, second in zip(left, right):
        if kind in ("and", "nand"):
            value = first == "1" and second == "1"
        elif kind in ("or", "nor"):
            value = first == "1" or second == "1"
        else:
            value = first != second
        if kind in ("nand", "nor", "xnor"):
            value = not value
        levels.append(bits(value))
    return shift("".join(levels), 1)


def verify_binary(run):
    """要求两种顺序都真正产生十六种输入跳变，不能只在静态四种输入上通过"""
    transitions = set(product("0123", repeat=2))
    problems = 0
    compared = 0
    for kind in BINARY:
        for sequence in ("lr", "rl"):
            name = "truth_" + kind + "_" + sequence
            for key, traces in run.boards[name].items():
                words = []
                for left, right in zip(traces["left"], traces["right"]):
                    words.append(str(2 * int(left) + int(right)))
                observed = set(zip(words[16:32], words[17:33]))
                run.check(observed == transitions, name + " 未覆盖全部跳变", key)
                expected = gate_wave(kind, traces["left"], traces["right"])
                if traces["gate"] != expected or traces["output"] != traces["gate"]:
                    problems = problems + 1
                compared = compared + 1
    return {"tested": compared, "differences": problems}


def verify_sources(run):
    """基准源、稳态和同步采样有问题时停止，以免误报门故障"""
    source = standard_input()
    for key, traces in run.boards["line"].items():
        run.check(traces["source"] == source, "拉杆", key)
        run.check(traces["wire"] == source, "入口粉线", key)
        run.check(traces["first"] == inverse(shift(source, 1)), "第一级非门", key)
        run.check(traces["second"] == traces["output"], "出口粉线", key)
    # 人工释放和正常按压使用同一只真实按钮，确认输入端实际宽度
    button = ["0"] * 73
    for start, width in ((2, 1), (12, 2), (22, 3), (32, 4), (44, 20)):
        button[start:start + width] = ["1"] * width
    reference = "".join(button)
    for name in ("release_first", "sample_first"):
        for key, traces in run.boards[name].items():
            run.check(traces["source"] == reference, "按钮实际时长", key)
            run.check(traces["wire"] == reference, "按钮入口线", key)
            run.check(traces["second"] == traces["output"], "按钮出口线", key)


def verify_terrain(run):
    """检查远端、跨阶、重接和第二路电源。有差异时报告原点和朝向"""
    for layout in ("flat", "step", "stairs", "wall"):
        name = "terrain_" + layout
        for key, traces in run.boards[name].items():
            expected = "0010000001100011100000000000000"
            run.check(traces["near"] == expected, name + " 近端", key)
            if layout == "wall":
                expected = "0" * len(expected)
            run.check(traces["far"] == expected, name + " 远端", key)
            run.check(traces["output"] == expected, name + " 末端", key)
    for key, traces in run.boards["sources"].items():
        expected = ""
        for first, second in zip(traces["source"], traces["aux"]):
            expected = expected + bits("1" in (first, second))
        run.check(traces["wire"] == expected, "双电源", key)
        run.check(traces["branch"] == expected, "双电源分支", key)


def word(traces):
    """把同一刻的四条蓝晶线合成一位十六进制数，和接线柱的读数逐刻比较"""
    values = ""
    for row in zip(traces["bit8"], traces["bit4"], traces["bit2"], traces["bit1"]):
        values = values + format(int("".join(row), 2), "x")
    return values


def verify_devices(run):
    """分别核对两种信号、原版执行器、单比特转换和全部十六个编码"""
    mismatches = {}
    for key, traces in run.boards["isolation"].items():
        blue = "00" + "1" * 6 + "0" * 22 + "1" * 6 + "0" * 11
        red = "0" * 16 + "9" * 6 + "0" * 8 + "9" * 6 + "0" * 11
        run.check(traces["blue"] == blue and traces["red"] == red, "红蓝隔离", key)
        run.check(traces["blue_lamp"][18] == "1", "红线接蓝灯", key)
        run.check(traces["red_lamp"] == "0" * len(blue), "红石灯隔离", key)
        lamp = traces["bridged_lamp"]
        run.check(lamp[4] == "1" and lamp[14] == "0" and lamp[33] == "1", "转换器接红石灯", key)
        hopper = traces["hopper_enabled"]
        run.check(hopper[4] == "0" and hopper[9] == "1" and hopper[33] == "0", "蓝晶线锁定漏斗", key)
    levels = ""
    for value in "0123456789abcdef":
        levels = levels + value * 3
    levels = levels + "0f" * 8 + "0000000"
    for name in ("codec_encode_true", "codec_encode_false"):
        wrong = 0
        for key, traces in run.boards[name].items():
            blue = word(traces)
            if name == "codec_encode_true":
                run.check(blue == levels, name + " 输入", key)
            else:
                run.check(traces["source"] == levels, name + " 输入", key)
                if blue != shift(levels, 1):
                    wrong = wrong + 1
                    continue
            if traces["power"] != shift(levels, 1):
                wrong = wrong + 1
        mismatches[name] = wrong
    for name in ("bridge_encode_true", "bridge_encode_false"):
        wrong = 0
        for key, traces in run.boards[name].items():
            source = levels
            on = "1"
            if name == "bridge_encode_true":
                source = standard_input()[:71]
                on = "f"
            run.check(traces["input"] == source, name + " 输入", key)
            output = ""
            for sample in shift(source, 1):
                if sample == "0":
                    output = output + "0"
                else:
                    output = output + on
            if traces["output"] != output:
                wrong = wrong + 1
        mismatches[name] = wrong
    for name in ("post_single_true", "post_single_false"):
        wrong = 0
        for key, traces in run.boards[name].items():
            if name == "post_single_true":
                source = standard_input()[:71]
                run.check(traces["input"] == source, name + " 输入", key)
            else:
                source = levels
                run.check(word(traces) == source, name + " 四位输入", key)
            # 两台编译码器各用一刻，中间的接线柱在同一轮更新中写入
            sent = shift(source, 1)
            if traces["sent"] != sent or traces["received"] != sent or traces["output"] != shift(source, 2):
                wrong = wrong + 1
        mismatches[name] = wrong
    return mismatches
