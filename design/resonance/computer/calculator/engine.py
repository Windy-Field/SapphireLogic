"""各运算区直接从按键寄存器取数。按下等号后，等信号传到灯屏才允许显示"""
from computer.calculator import angles, arithmetic, division
from computer.calculator.circuit import BITS, LOW
from computer.calculator.decimal_units import decimal_windows, to_binary

# 这些数字是各段串联的非门数。与门负责把延时段接起来，每个与门也占一刻
ENTRY_GUARD = 12
FIRST_STEPS = (2, 4, 8)
DISPLAY_STEPS = (2, 16, 10, 10)


def merge(board, first, second):
    """两组数据中至多有一组有效，将相同权值的线用或门接在一起"""
    result = list(first)
    for index, signal in enumerate(second):
        result[index] = board.either(result[index], signal)
    return result


class Engine:
    """乘法和除法各有固定的传输路径，加减法器还负责开方的余数"""

    def __init__(self, board, left, right):
        """保留原来的十进制输入给上排灯窗，检查除数和角度"""
        self.board = board
        self.left = left
        self.right = right
        self.separate = board.either("divide", "root")
        self.angle = board.either("sine", "cosine")
        self.negative = None
        zero = board.both("divide", board.invert(board.any(right)))
        # 两位输入中只有 91 至 99 超出第一象限，它们的十位为九且个位不为零
        nine = board.both(right[BITS], right[BITS + 3])
        too_large = board.both(nine, board.any(right[:BITS]))
        self.error = board.either(zero, board.both(self.angle, too_large))

    def build(self):
        """机架内部用二进制传输，最后共用一组电路转回十进制"""
        board = self.board
        board.section = "operand"
        left = to_binary(board, self.left)
        right = to_binary(board, self.right)
        whole, square = division.root(board, self.right, len(right))
        simple = self.addition(left, right, square)
        product = self.multiplication(left, right)
        quotient, remainder = division.divide(board, left, right, "divide")
        board.section = "answer"
        number = merge(board, product, merge(board, simple, remainder))
        separate = merge(board, quotient, whole)
        digits = decimal_windows(board, number, separate)
        self.display_clock()
        return angles.combine(board, self.angle, self.right, digits)

    def addition(self, left, right, square):
        """开方时左边送入平方数，右边送入原数，两者相差的数就是余数"""
        board = self.board
        board.section = "addition"
        regular = board.either("add", "subtract")
        first = merge(board, board.mask(regular, left), square)
        second = board.mask(board.either(regular, "root"), right)
        subtract = board.either("subtract", "root")
        value, negative = arithmetic.magnitude(board, first, second, subtract)
        self.negative = board.both("subtract", negative)
        return value

    def multiplication(self, left, right):
        """乘法把右边的数送到乘数端，平方则把左边的数同时接到两端"""
        board = self.board
        board.section = "product"
        normal = board.mask("multiply", right)
        same = board.mask("square", left)
        multiplier = merge(board, normal, same)
        return arithmetic.product(board, left, multiplier)

    def display_clock(self):
        """最后一次写入后就开始等待，按等号时只需等剩下的时间"""
        board = self.board
        board.section = "sequencer"
        quiet = board.gate("nor", "changed", "clear")
        # 每段把本次写入的脉冲拉长。即使只按了一刻，快慢两条线之间也不会漏出空隙
        previous = board.gate("or", quiet, LOW)
        stable = board.both(quiet, previous)
        for delay in FIRST_STEPS:
            stable = board.both(stable, board.delay(stable, delay))

        # 各运算按需要从同一条延时线上取信号，输入下一位后旧信号立即失效
        regular = board.either("add", "subtract")
        powers = board.either("square", "root")
        longer = board.either("multiply", "divide")
        modes = (self.angle, regular, powers, longer)
        ready = []
        stage = stable
        for index, mode in enumerate(modes):
            stage = board.both(stage, board.delay(stage, DISPLAY_STEPS[index]))
            ready.append(board.both(mode, stage))
        # 快速按下等号时，先让最后一位数字的写入脉冲通过按键编码器
        safe = board.both("started", board.delay("started", ENTRY_GUARD))
        show = board.both(stable, board.any(ready))
        board.add("finished", "and", [safe, show])
