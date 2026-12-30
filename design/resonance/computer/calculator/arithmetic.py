"""把同一权值的信号并排接入全加器，不用反复写回中间结果"""
from computer.calculator.circuit import LOW


def add_bit(board, left, right, carry):
    """接出一位和与进位。第三个输入留空时只用一只异或门和一只与门"""
    partial = board.different(left, right)
    value = board.different(partial, carry)
    direct = board.both(left, right)
    passed = board.both(partial, carry)
    return value, board.either(direct, passed)


def carries(board, direct, passes, incoming=LOW):
    """把相邻两位编成一组，返回每一位收到的进位和最左端的总进位"""
    signals = [incoming]
    for index, local in enumerate(direct):
        previous = signals[-1]
        through = passes[index]
        if index >= 2 and index % 2 == 0 and signals[index - 1]:
            # 先算出两位自身的进位，以及它们能不能一起放行更低位的进位
            local = board.either(local, board.both(through, direct[index - 1]))
            through = board.both(through, passes[index - 1])
            previous = signals[index - 1]
        passed = board.both(through, previous)
        signals.append(board.either(local, passed))
    return signals


def add_rows(board, left, right, carry=LOW, keep_carry=True):
    """接好最后两行，已知不会溢出时省去最高位的进位门"""
    if len(left) != len(right):
        raise ValueError("相加的两行长度不同")
    partial = []
    direct = []
    for index, first in enumerate(left):
        second = right[index]
        partial.append(board.different(first, second))
        if keep_carry or index < len(left) - 1:
            direct.append(board.both(first, second))
    signals = carries(board, direct, partial, carry)
    result = []
    for index, value in enumerate(partial):
        result.append(board.different(value, signals[index]))
    if keep_carry:
        result.append(signals[-1])
    return result


def columns(width):
    """每一列只放同一权值的信号，最右边的一列对应列表下标零"""
    result = []
    for index in range(width):
        result.append([])
    return result


def reduce_height(board, original, height):
    """每层只用上一层的输入。进位送到下一层的左邻列，同一层不用等它"""
    reduced = columns(len(original))
    for index, source in enumerate(original):
        remaining = list(source)
        while len(remaining) + len(reduced[index]) > height:
            first = remaining.pop()
            second = remaining.pop()
            carry = LOW
            if len(remaining) + len(reduced[index]) >= height:
                carry = remaining.pop()
            value, extra = add_bit(board, first, second, carry)
            reduced[index].append(value)
            reduced[index + 1].append(extra)
        reduced[index].extend(remaining)
    return reduced


def product(board, left, right):
    """与门并行生成部分积，再用 Dadda 树把七行压成两行"""
    terms = columns(len(left) + len(right) - 1)
    for row, multiplier in enumerate(right):
        for column, value in enumerate(left):
            terms[row + column].append(board.both(value, multiplier))
    # 从两行向前推，每层最多接入下一层行数的一倍半
    heights = [2]
    while heights[-1] * 3 // 2 < len(right):
        heights.append(heights[-1] * 3 // 2)
    for height in reversed(heights):
        terms = reduce_height(board, terms, height)
    first = []
    second = []
    for column in terms:
        first.append(column[0])
        if len(column) == 2:
            second.append(column[1])
        else:
            second.append(LOW)
    return add_rows(board, first, second)


def magnitude(board, left, right, subtract):
    """用补码做减法。差为负时，保留最低的一个 1 并反转它左边的各位"""
    signed = []
    for bit in right:
        signed.append(board.different(bit, subtract))
    total = add_rows(board, left, signed, subtract)
    carry = total.pop()
    negative = board.both(subtract, board.invert(carry))
    result = []
    below = LOW
    for index, bit in enumerate(total):
        flip = board.both(negative, below)
        result.append(board.different(bit, flip))
        if index < len(total) - 1:
            below = board.either(below, bit)
    result.append(board.both(carry, board.invert(subtract)))
    return result, negative
