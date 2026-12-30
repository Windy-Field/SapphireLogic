"""键盘和灯屏每四根线表示一个十进制数位，运算区用七根线表示零至九十九"""
from computer.calculator.arithmetic import add_bit, add_rows
from computer.calculator.circuit import BITS, LOW


def to_binary(board, digits):
    """十位乘十等于向左移一位再加上向左移三位，两组连线和个位一起相加"""
    tens = digits[BITS:]
    units = digits[:BITS]
    doubled = [LOW] + tens + [LOW, LOW]
    eightfold = [LOW, LOW, LOW] + tens
    # 权值为 8 和 16 的两列分别接全加器和半加器，进位先放在下一列
    eight, to_sixteen = add_bit(board, units[3], doubled[3], eightfold[3])
    sixteen, to_thirty_two = add_bit(board, doubled[4], eightfold[4], LOW)
    low = units[:3] + [eight, to_sixteen, to_thirty_two, LOW]
    high = doubled[:3] + [LOW, sixteen] + eightfold[5:]
    return add_rows(board, low, high, keep_carry=False)


def shift_digit(board, digit, incoming):
    """当前数字乘二再接入一位。达到五的数字先加三，左移后能同时送出十进制进位"""
    odd, two, four, eight = digit
    pair = board.either(odd, two)
    carry = board.either(eight, board.both(four, pair))
    first = board.different(odd, carry)
    change = board.both(carry, board.invert(odd))
    second = board.different(two, change)
    # 加三后权值为四的位只在原数字为四或九时点亮
    plain_four = board.gate("nor", pair, board.invert(four))
    nine = board.both(eight, odd)
    third = board.either(plain_four, nine)
    return [incoming, first, second, third], carry


def split_digit(board, word, first_bits):
    """从高位向低位依次接入，得到个位和送给上一位数码窗的二进制信号"""
    digit = word[-first_bits:] + [LOW] * (BITS - first_bits)
    upper = []
    for bit in reversed(word[:-first_bits]):
        digit, carry = shift_digit(board, digit, bit)
        upper.append(carry)
    upper.reverse()
    return digit, upper


def decimal_windows(board, number, separate):
    """除法和开方可直接把商或整数根送入左边两窗，右边只显示余数"""
    board.section = "units"
    # 最大乘积是 9801，高四位最多是九，可以直接接入第一级
    ones, higher = split_digit(board, number, 4)
    board.section = "tens"
    tens, higher = split_digit(board, higher, 3)
    if len(higher) != len(separate):
        raise ValueError("左侧两个数码窗的输入不完整")
    for index, signal in enumerate(separate):
        higher[index] = board.either(higher[index], signal)
    board.section = "hundreds"
    hundreds, thousands = split_digit(board, higher, 3)
    return ones + tens + hundreds + thousands
