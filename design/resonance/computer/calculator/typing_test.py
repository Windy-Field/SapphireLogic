"""按真实按键顺序逐刻检查灯屏，把每道算式的等号对齐到第零刻方便计时"""
from computer.calculator.keyboard import BINARY, PREFIX

# 对应蓝晶按钮的弹起时间、连续右键间隔和指示灯的余亮
HOLD = 20
GAP = 4
NORMAL_GAP = 25
AFTERGLOW = 4
LIMIT = 80
# 读数稳定后继续检查一段时间，不能漏掉迟来的错误脉冲
OBSERVE = 140


def number(keys, value, padded):
    """慢速测试输入完整的两位数，快速测试省去十位上的零"""
    if padded and value < 10:
        keys.append("digit0")
    for digit in str(value):
        keys.append("digit" + digit)


def keys_for(operation, first, second, padded=False):
    """平方键放在数字后面，根号和三角函数放在数字前面"""
    keys = []
    function = "key_" + operation
    if operation in PREFIX:
        keys.append(function)
    number(keys, first, padded)
    if operation not in PREFIX:
        keys.append(function)
    if operation in BINARY:
        number(keys, second, padded)
    keys.append("equals")
    return keys


def key_times(keys, gap, variation):
    """不同按键可连续点击，同一个按键必须等它弹起后再按"""
    times = []
    released = {}
    tick = 0
    for key in keys:
        tick = max(tick, released.get(key, 0))
        times.append(tick)
        released[key] = tick + HOLD + 1
        wait = gap
        if variation is not None:
            wait = wait + (variation + tick) % 7
        tick = tick + wait
    return times


def record(changes, keys, times, case):
    """每个测试占一位，记录各个按键相对等号的按下和弹起时间"""
    for index, key in enumerate(keys):
        tick = times[index] - times[-1]
        for instant in (tick, tick + HOLD):
            signals = changes.setdefault(instant, {})
            signals[key] = signals.get(key, 0) | (1 << case)


def events(operation, left, right, gap, irregular):
    """同时安排同种运算的所有输入，避免把重复按键的等待时间计入运算时间"""
    changes = {}
    for index, first in enumerate(left):
        second = right[index]
        keys = keys_for(operation, first, second, gap == NORMAL_GAP)
        variation = None
        if irregular:
            variation = first + second
        times = key_times(keys, gap, variation)
        record(changes, keys, times, index)
    return changes


def result_lines(board):
    """只读下排数字、符号和错误灯，输入区的变化不影响计时"""
    lines = set()
    for label, signal in board.outputs.items():
        if label.startswith("out") or label in ("equal", "error", "decimal", "remainder"):
            lines.add(signal)
    return lines


def run(bench, changes, restart=False):
    """从按等号到读数稳定，结果灯只能由暗变亮，工作灯熄灭后不许再改动答案"""
    lines = result_lines(bench.board)
    busy = bench.board.outputs["busy"]
    seen = 0
    last = 0
    # 每一位是一道算式。断电四刻后，才把对应的工作灯记成熄灭
    waiting = [0] * AFTERGLOW
    for tick in range(min(changes), OBSERVE):
        for key, mask in changes.get(tick, {}).items():
            bench.state[key] = bench.state[key] ^ mask
        before = bench.state
        bench.tick()
        after = bench.state
        if restart and tick < -1:
            continue
        if tick == -1:
            for signal in lines:
                if after[signal]:
                    raise ValueError("等号尚未按下，结果灯已亮 " + signal)
        seen = seen | after[busy]
        off = waiting.pop(0)
        waiting.append(seen & ~after[busy])
        if off & after[busy]:
            raise ValueError("工作灯熄灭后又亮了")
        if before[busy] != after[busy]:
            last = max(last, tick + 1 + AFTERGLOW)
        for signal in lines:
            if before[signal] == after[signal]:
                continue
            changed = before[signal] ^ after[signal]
            if changed & off:
                raise ValueError("工作灯熄灭后答案还有变化 " + signal)
            if tick < 0 or before[signal] & ~after[signal]:
                raise ValueError("运算中途亮出了错误笔画 " + signal + " " + str(tick))
            last = max(last, tick + 1)
    if seen != bench.high or after[busy] or after["finished"] != bench.high:
        raise ValueError("工作灯没有正确亮起并熄灭")
    if bench.tick() or last > LIMIT:
        raise ValueError("灯屏未及时稳定 " + str(last))
    return last


def restart_keys(previous, following, delay):
    """第一道题按等号后等指定刻数再清零，清零键一弹起就开始输入下一题"""
    old = keys_for(previous[0], previous[1], previous[2])
    new = keys_for(following[0], following[1], following[2])
    times = key_times(old, GAP, None)
    clear = times[-1] + delay
    times.append(clear)
    for instant in key_times(new, GAP, None):
        times.append(clear + HOLD + 1 + instant)
    return old + ["clear"] + new, times
