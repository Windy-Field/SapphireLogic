"""正弦只读表。制表时把每一位化成与门和或门，放进世界的只有物理电路"""
import math

from computer.calculator.circuit import BITS, LOW

# 按整数度查表，数码窗保留两位小数
QUADRANT = 90
SCALE = 100


def select_digit(board, word):
    """四根数据线译成十条选择线。例如数字五只接通第六条线"""
    rows = []
    for number in range(10):
        terms = []
        for position, signal in enumerate(word):
            if number & (1 << position):
                terms.append(signal)
            else:
                terms.append(board.invert(signal))
        low = board.both(terms[0], terms[1])
        high = board.both(terms[2], terms[3])
        rows.append(board.both(low, high))
    return rows


def pattern(angle):
    """建造时决定哪一条选择线需要接到哪些位，0.50 对应三个十进制位 050"""
    value = round(math.sin(math.radians(angle)) * SCALE)
    ones = value % 10
    tens = value // 10 % 10
    hundreds = value // 100
    return ones | (tens << BITS) | (hundreds << (2 * BITS))


def contacts(board, units, active):
    """把同一排要点亮的个位接到或门，超过一半时改接剩余的线再取反"""
    if not active:
        return LOW
    if len(active) == len(units):
        return board.invert(LOW)
    invert = len(active) > len(units) // 2
    chosen = []
    for index, signal in enumerate(units):
        if (index in active) != invert:
            chosen.append(signal)
    result = board.any(chosen)
    if invert:
        return board.invert(result)
    return result


def sine_table(board, angle):
    """行线选十位，列线选个位。每个输出由对应行列的交点共同决定"""
    board.section = "angles"
    units = select_digit(board, angle[:BITS])
    tens = select_digit(board, angle[BITS:])
    lines = []
    for bit in range(2 * BITS + 1):
        used = []
        for row, selected in enumerate(tens):
            active = set()
            for column in range(10):
                number = row * 10 + column
                if number <= QUADRANT and pattern(number) & (1 << bit):
                    active.add(column)
            if active:
                columns = contacts(board, units, active)
                used.append(board.both(selected, columns))
        lines.append(board.any(used))
    return lines


def complement(board, digits):
    """从九十度减去输入角度。个位非零时从十位借一，两个数位同时计算"""
    odd, two, four, eight = digits[:BITS]
    borrow = board.any(digits[:BITS])
    lower = board.different(odd, two)
    # 个位为零时不变，其余情况用十减去个位
    units = [odd]
    units.append(board.both(borrow, board.invert(lower)))
    units.append(board.different(four, board.both(odd, two)))
    units.append(board.both(lower, board.gate("nor", four, eight)))

    # 十位原本是九，借位后是八。借位线决定从哪个数开始减
    odd, two, four, eight = digits[BITS:]
    take = board.both(odd, borrow)
    middle = board.either(take, two)
    tens = [board.gate("xnor", odd, borrow)]
    tens.append(board.different(two, take))
    tens.append(board.different(four, middle))
    tens.append(board.gate("nor", middle, board.either(four, eight)))
    return units + tens


def combine(board, enabled, entered, output):
    """角度直接从十进制按键寄存器接入，不必绕过二进制乘除法器再转回来"""
    board.section = "angles"
    angle = board.mask(enabled, entered)
    address = board.select("cosine", complement(board, angle), angle)
    digits = sine_table(board, address)
    board.section = "answer"
    result = board.mask(board.invert(enabled), output)
    for index, signal in enumerate(digits):
        result[index] = board.either(result[index], signal)
    return result
