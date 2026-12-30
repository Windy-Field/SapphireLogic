"""二进制长除法与整数开方，商和整数根共用左边的两扇灯窗"""
from computer.calculator.arithmetic import carries
from computer.calculator.circuit import BITS, LOW

# 输入最多是九十九，二进制的最高三位最多为六，整数平方根只有零到九
LEADING_BITS = 3
SQUARES = (1, 4, 9, 16, 25, 36, 49, 64, 81)


def trial_subtraction(board, current, divisor):
    """每位先准备减法要翻转的位。两边相等时，借位可以从低位传到高位"""
    direct = []
    passes = []
    for index, bit in enumerate(current):
        other = divisor[index]
        direct.append(board.gate("nor", bit, board.invert(other)))
        if index == 0:
            passes.append(LOW)
        else:
            passes.append(board.gate("xnor", bit, other))
    borrowed = carries(board, direct, passes)
    flips = []
    for index in range(len(current)):
        flips.append(board.different(divisor[index], borrowed[index]))
    return flips, borrowed[-1]


def leading_digits(board, bits, divisor, enabled):
    """最高三位只可能是零到六。除以一和二直接移线，六除以三单独接出商二"""
    odd, two, four = bits
    fits = board.both(enabled, board.invert(board.any(divisor[LEADING_BITS:])))
    small = board.both(fits, board.invert(divisor[2]))
    one = board.both(small, board.both(divisor[0], board.invert(divisor[1])))
    pair = board.both(small, board.both(divisor[1], board.invert(divisor[0])))
    three = board.both(small, board.both(divisor[1], divisor[0]))
    six_by_three = board.both(three, board.both(four, two))

    # 其余情况下最多能减一次，商和余数可以从同一次试减读出
    handled = board.any([one, pair, six_by_three])
    flips, borrow = trial_subtraction(board, bits, divisor)
    subtract = board.both(board.gate("nor", borrow, handled), fits)
    high = board.both(one, four)
    middle = board.any([board.both(one, two), board.both(pair, four), six_by_three])
    low = board.any([board.both(one, odd), board.both(pair, two), subtract])
    remainder = []
    for index, bit in enumerate(bits):
        # 除以二时只留下奇偶位，另外两种整除的情况没有余数
        keep = board.invert(handled)
        if index == 0:
            keep = board.gate("nor", one, six_by_three)
        kept = board.both(keep, bit)
        change = board.both(subtract, flips[index])
        remainder.append(board.different(kept, change))
    return [high, middle, low], remainder


def divide(board, dividend, divisor, enabled):
    """先并行求出商的最高三位，剩下四位按长除法从左往右接"""
    board.section = "divide"
    numerator = board.mask(enabled, dividend)
    denominator = board.mask(enabled, divisor)
    blocked = board.invert(enabled)
    leading = numerator[-LEADING_BITS:]
    quotient, remainder = leading_digits(board, leading, denominator, enabled)
    for bit in reversed(numerator[:-LEADING_BITS]):
        current = [bit] + remainder
        flips, borrow = trial_subtraction(board, current, denominator)
        # 除数的更高位仍为 1 时，即使低位够减，也必须把这一位商写成零
        above = board.any(denominator[len(current):])
        limit = board.either(blocked, above)
        enough = board.gate("nor", limit, borrow)
        quotient.append(enough)
        remainder = []
        for index, change in enumerate(flips):
            selected = board.both(enough, change)
            remainder.append(board.different(current[index], selected))
    quotient.reverse()
    # 余数比除数小。除数没用到的高位提前关掉，借位还在传播时也不会误触发十进制译码
    for index in range(LEADING_BITS, len(remainder)):
        possible = board.any(denominator[index:])
        remainder[index] = board.both(possible, remainder[index])
    return quotient, remainder


def at_least(board, digit, threshold):
    """从最低位向上接比较器，判断一个十进制数位有没有达到给定门槛"""
    # 大于等于门槛，等价于严格大于它前面的那个数
    previous = threshold - 1
    greater = LOW
    for index, bit in enumerate(digit):
        if previous & (1 << index):
            greater = board.both(bit, greater)
        else:
            greater = board.either(bit, greater)
    return greater


def root_steps(board, digits):
    """比较个位和十位，把能达到的平方数依次点亮，零不会点亮任何一条"""
    steps = []
    for square in SQUARES:
        tens = square // 10
        units = square % 10
        higher = at_least(board, digits[BITS:], tens + 1)
        last = at_least(board, digits[:BITS], units)
        if tens > 0:
            last = board.both(last, at_least(board, digits[BITS:], tens))
        steps.append(board.either(higher, last))
    return steps


def encode_steps(board, steps, values, width):
    """只在某一位发生翻转的门槛接入异或门，把连续的亮线转回二进制"""
    result = []
    for bit in range(width):
        active = LOW
        previous = 0
        for index, value in enumerate(values):
            if (previous ^ value) & (1 << bit):
                active = board.different(active, steps[index])
            previous = value
        result.append(active)
    return result


def root(board, digits, width):
    """同时接出整数根和对应的平方，主减法器再用平方求出余数"""
    board.section = "root"
    steps = root_steps(board, board.mask("root", digits))
    roots = range(1, len(SQUARES) + 1)
    result = encode_steps(board, steps, roots, BITS)
    result.extend([LOW] * (width - BITS))
    square = encode_steps(board, steps, SQUARES, width)
    return result, square
