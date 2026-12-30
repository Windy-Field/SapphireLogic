"""离线检查门延迟和寄存器。游戏中只放方块，不加载这段测试代码"""
from computer.layout import design
from computer.inputs import BITS
from computer.netlist import BINARY, Pixel

# 标准七段字形只在测试里用来核对实体门的结果
GLYPHS = ("abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg")


def evaluate(device, signals):
    """读取前一刻的输入，按与游戏相同的真值表计算本门的新值"""
    first = signals[device.inputs[0]]
    if device.kind == "not":
        return not first
    second = signals[device.inputs[1]]
    if device.kind == "and":
        return first and second
    if device.kind == "or":
        return first or second
    if device.kind == "xor":
        return first != second
    if device.kind == "nor":
        return not (first or second)
    if device.kind == "nand":
        return not (first and second)
    if device.kind == "xnor":
        return first == second
    raise ValueError(device.kind)


class Bench:
    """每个门传播一游戏刻，所有器件只读上一刻的值"""

    def __init__(self, board):
        """从空寄存器开始，模拟一次复位使反馈电路稳定"""
        self.board = board
        self.signals = {}
        self.gates = []
        for name, device in board.sources.items():
            self.signals[name] = False
            if device.kind in BINARY or device.kind == "not":
                self.gates.append(device)
        for name in board.drivers:
            self.signals[name] = False
        self.signals.update(board.settings)
        self.press("reset", 80)

    def wait(self, ticks):
        """推进模拟时间。输入静止时，结果稳定就可以提前结束"""
        for tick in range(ticks):
            next_state = self.signals.copy()
            for device in self.gates:
                next_state[device.name] = evaluate(device, self.signals)
            for name, drivers in self.board.drivers.items():
                next_state[name] = False
                for source in drivers:
                    if next_state[source]:
                        next_state[name] = True
                        break
            if self.signals == next_state:
                return
            self.signals = next_state

    def press(self, button, duration=20):
        """按下一个普通蓝晶按钮，松开后让电路稳定"""
        self.signals[button] = True
        self.wait(duration)
        self.signals[button] = False
        self.wait(60)

    def write(self, row, opcode, value):
        """模拟拨动一行六个拉杆，程序不依赖其他行的内容"""
        word = f"{opcode:02b}{value:04b}"
        for index in range(len(word)):
            self.signals[f"bit{row}_{index}"] = word[index] == "1"

    def display(self):
        """将面板上真实的四根输出线按位权相加"""
        value = 0
        for weight in BITS:
            if self.signals["acc" + str(weight)]:
                value = value + weight
        return value

    def state(self):
        """读取累加器、进位或借位、程序地址和停机状态"""
        pc = 2 * int(self.signals["pc2"]) + int(self.signals["pc1"])
        return self.display(), self.signals["flag"], pc, self.signals["done"]


def check_run():
    """手动与自动分别走完示例，复位后再检查一次"""
    bench = Bench(design())
    assert bench.state() == (0, False, 0, False)
    for result in (5, 11, 15, 13):
        bench.press("step")
        print("Step", bench.state())
        assert bench.display() == result
    assert bench.signals["done"]
    bench.press("step")
    assert bench.display() == 13
    bench.press("reset")
    assert bench.state() == (0, False, 0, False)
    bench.signals["run"] = True
    bench.wait(500)
    print("Automatic", bench.state())
    assert bench.state() == (13, False, 0, True)


def expected(opcode, first, operand):
    """测试的参考答案采用普通整数运算，仅用于对照门电路输出"""
    if opcode == 0:
        value = operand
    elif opcode == 1:
        value = first + operand
    elif opcode == 2:
        value = first ^ operand
    else:
        value = first - operand
    return value % 16, value < 0 or value >= 16


def check_screen():
    """逐一装入 0 到 15，对照每一盏数码灯、取指刻度和停机星"""
    bench = Bench(design())
    for first in range(0, 16, 4):
        for row in range(4):
            bench.write(row, 0, first + row)
        bench.press("reset")
        check_pixels(bench, 0, 0)
        for row in range(4):
            bench.press("step")
            check_pixels(bench, first + row, row + 1)
    print("Verified decimal display 00 through 15")


def check_pixels(bench, number, next_row):
    """第一个数码窗读十位，第二个读个位。停机后两侧取指灯全灭"""
    expected_signals = set()
    for segment in GLYPHS[number // 10]:
        expected_signals.add("left" + segment)
    for segment in GLYPHS[number % 10]:
        expected_signals.add("right" + segment)
    if next_row == 4:
        expected_signals.add("star")
    else:
        expected_signals.add("leftRow" + str(next_row))
        expected_signals.add("rightRow" + str(next_row))
    pixels = 0
    for part in bench.board.components.values():
        if isinstance(part, Pixel):
            pixels = pixels + 1
            lit = bench.signals[part.inputs[0]]
            expected_light = part.name[:-1] in expected_signals
            if lit != expected_light:
                raise ValueError(f"{number} 的灯位 {part.name} 亮灭错误")
    if pixels != 68:
        raise ValueError("屏幕灯位不完整")


def check_words():
    """逐一验证四个操作、十六个初值与十六个操作数的全部组合"""
    bench = Bench(design())
    cases = 0
    for opcode in range(4):
        for first in range(16):
            for operand in range(16):
                bench.write(0, 0, first)
                bench.write(1, opcode, operand)
                bench.press("reset")
                bench.press("step")
                bench.press("step")
                actual = bench.state()[:2]
                answer = expected(opcode, first, operand)
                if actual != answer:
                    raise AssertionError((first, opcode, operand, actual, answer))
                cases = cases + 1
    print("Verified", cases, "combinations")


if __name__ == "__main__":
    check_run()
    check_screen()
    check_words()
