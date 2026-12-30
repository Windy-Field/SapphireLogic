"""逐刻核对实体接线表。批量测试用整数的每一位代表一台独立的机器，不进入游戏"""
from math import isqrt, sin, cos, radians

from computer.calculator import typing_test
from computer.calculator.circuit import LOW
from computer.calculator.design import calculator
from computer.calculator.keyboard import ACTIONS, UNARY, PREFIX
from computer.testbench import GLYPHS

SETTLE = typing_test.OBSERVE
# 选取连续进位、负数、零、除零和角度越界，交替输入容易发现上一题留下的脉冲
EXAMPLES = (
    ("multiply", 99, 99), ("divide", 97, 9), ("subtract", 38, 89), ("root", 37, 0),
    ("square", 79, 0), ("cosine", 78, 0), ("sine", 30, 0), ("add", 99, 99),
    ("divide", 8, 0), ("sine", 91, 0), ("divide", 0, 1), ("add", 1, 2)
)
CANCEL_AT = (4, 13, 31, 55, 81, 125)


def gate(kind, first, second, high):
    """只按七种门的真值计算一拍，所有门同时读取前一拍的信号"""
    if kind == "and":
        return first & second
    if kind == "or":
        return first | second
    if kind == "xor":
        return first ^ second
    if kind == "not":
        return high ^ first
    if kind == "xnor":
        return high ^ (first ^ second)
    if kind == "nor":
        return high ^ (first | second)
    if kind == "nand":
        return high ^ (first & second)
    raise ValueError("未知的门 " + kind)


class Bench:
    """离线以位并行的方式执行同一套按钮、时钟和存储电路"""

    def __init__(self, board, count):
        """每一组测试从空寄存器起步，先让非门和反馈线路稳定"""
        self.board = board
        self.high = (1 << count) - 1
        self.state = {LOW: 0}
        self.previous = {}
        self.gates = []
        self.memory = []
        for name, part in board.parts.items():
            self.state[name] = 0
            if part.kind == "memory":
                self.memory.append(part)
                self.previous[name] = 0
            elif part.kind != "button":
                self.gates.append(part)
        self.state["clear"] = self.high
        self.wait(SETTLE)
        self.state["clear"] = 0
        self.wait(SETTLE)

    def tick(self):
        """与实际存储单元一样，复位优先，只有时钟上升沿才写入数据"""
        old = self.state
        new = old.copy()
        for part in self.gates:
            first = old[part.inputs[0]]
            second = 0
            if part.kind != "not":
                second = old[part.inputs[1]]
            new[part.name] = gate(part.kind, first, second, self.high)
        for part in self.memory:
            source, clock, reset = part.inputs
            edge = old[clock] & (self.high ^ self.previous[part.name])
            self.previous[part.name] = old[clock]
            unchanged = old[part.name] & (self.high ^ edge)
            value = unchanged | (old[source] & edge)
            new[part.name] = value & (self.high ^ old[reset])
        self.state = new
        return old != new

    def wait(self, ticks):
        """电路完全稳定后不再做无效的空拍"""
        for index in range(ticks):
            if not self.tick():
                # 时钟记忆也必须稳定，避免略过下降沿
                if not self.tick():
                    break

    def clear(self):
        """按下蓝晶按钮清零，等它弹起，再让各条线路完全稳定"""
        self.state["clear"] = self.high
        self.wait(typing_test.HOLD)
        self.state["clear"] = 0
        self.wait(SETTLE)

    def lit(self, name, case):
        """只读灯背后的线，不根据预期答案推断显示内容"""
        signal = self.board.outputs[name]
        return bool(self.state[signal] & (1 << case))

    def read(self, prefix, case):
        """用独立七段字形表解读指定数码窗"""
        parts = ""
        for segment in "abcdefg":
            if self.lit(prefix + "_" + segment, case):
                parts = parts + segment
        if not parts:
            return " "
        if prefix.startswith("out"):
            if parts == "g":
                return "-"
            if parts == "adefg":
                return "E"
        if parts not in GLYPHS:
            raise ValueError("未知显示 " + prefix + " " + parts)
        return str(GLYPHS.index(parts))

    def text(self, case):
        """将四位结果灯、分隔灯与负号还原成读者看到的答案"""
        value = ""
        for place in range(3, -1, -1):
            if place == 1 and self.lit("decimal", case):
                value = value + "."
            if place == 1 and self.lit("remainder", case):
                value = value + ":"
            value = value + self.read("out" + str(place), case)
        if self.lit("error", case):
            if value.strip() != "E" or self.lit("equal", case):
                raise ValueError("错误灯和有效读数同时亮起")
            return "E"
        if not self.lit("equal", case):
            raise ValueError("缺少等号")
        return value.strip()


def expected(operation, left, right):
    """仅在测试里用常规算术作对照，生成器不能调用这里的答案"""
    if operation == "add":
        return str(left + right)
    if operation == "subtract":
        return str(left - right)
    if operation == "multiply":
        return str(left * right)
    if operation == "divide":
        if right == 0:
            return "E"
        return f"{left // right:02d}:{left % right:02d}"
    if operation == "square":
        return str(left * left)
    if operation == "root":
        root = isqrt(left)
        return f"{root:02d}:{left - root * root:02d}"
    if operation in ("sine", "cosine"):
        if left > 90:
            return "E"
        if operation == "sine":
            return f"{sin(radians(left)):.2f}"
        return f"{cos(radians(left)):.2f}"
    raise ValueError(operation)


def check_operation(board, operation):
    """穷举每种操作的全部两位输入，并核对等号前后的灯屏"""
    left = []
    right = []
    count = 100
    if operation in UNARY:
        count = 1
    for first in range(100):
        for second in range(count):
            left.append(first)
            right.append(second)
    bench = Bench(board, len(left))
    times = []
    normal = typing_test.NORMAL_GAP
    fast = typing_test.GAP
    for gap, irregular in ((normal, False), (fast, False), (fast, True)):
        changes = typing_test.events(operation, left, right, gap, irregular)
        times.append(typing_test.run(bench, changes))
        verify_results(bench, operation, left, right, gap == normal)
    print("CALCULATOR", operation, len(left), "cases x 3, display ticks", times, flush=True)


def verify_input(bench, operation, case, first, second, padded):
    """普通测试输入两位，快速测试省去个位数前面的零"""
    side = "left"
    if operation in PREFIX:
        side = "right"
    label = str(first).rjust(2)
    if padded:
        label = f"{first:02d}"
    given = bench.read(side + "Tens", case) + bench.read(side + "Units", case)
    if given != label:
        raise ValueError(f"第一个数 {first} 显示成 {given}")
    if operation not in UNARY:
        given = bench.read("rightTens", case) + bench.read("rightUnits", case)
        label = str(second).rjust(2)
        if padded:
            label = f"{second:02d}"
        if given != label:
            raise ValueError(f"第二个数 {second} 显示成 {given}")


def verify_results(bench, operation, left, right, padded):
    """从灯背后的真实接线读数，检查输出和按下清零后的所有存储位"""
    for case, first in enumerate(left):
        second = right[case]
        verify_input(bench, operation, case, first, second, padded)
        wanted = expected(operation, first, second)
        result = bench.text(case)
        if result != wanted:
            raise ValueError(f"{first} {operation} {second} 应为 {wanted}，得到 {result}")
    bench.clear()
    for part in bench.memory:
        if bench.state[part.name]:
            raise ValueError("清零失败 " + part.name)


def check_restart(board):
    """覆盖刚按下等号、仍在运算和答案已亮三种情况下的清零"""
    changes = {}
    cases = []
    for first in EXAMPLES:
        for second in EXAMPLES:
            for wait in CANCEL_AT:
                keys, times = typing_test.restart_keys(first, second, wait)
                typing_test.record(changes, keys, times, len(cases))
                cases.append((first, second, wait))
    bench = Bench(board, len(cases))
    ticks = typing_test.run(bench, changes, restart=True)
    for index, case in enumerate(cases):
        previous, following, delay = case
        operation, first, second = following
        verify_input(bench, operation, index, first, second, False)
        if bench.text(index) != expected(operation, first, second):
            raise ValueError(f"{previous} 经过 {delay} 刻清零后影响了 {following}")
    print("CALCULATOR restart", len(cases), "cases, display ticks", ticks, flush=True)


def check():
    """同一台机器分别接受正常输入、四刻连按、交错输入和中途清零"""
    board = calculator()
    for operation in ACTIONS:
        check_operation(board, operation)
    check_restart(board)


if __name__ == "__main__":
    check()
