"""四位二进制译成七段灯屏，操作符与负号也各有独立的蓝晶导线"""
from computer.calculator.circuit import BITS, RESULT_DIGITS


def decode(board, word):
    """只取零至九的合法组合，共用相同的中间信号"""
    odd, two, four, eight = word
    same = board.gate("xnor", four, odd)
    upper = board.either(two, eight)
    top = board.either(same, upper)
    pair = board.gate("xnor", two, odd)
    no_four = board.invert(four)
    upper_right = board.either(no_four, pair)
    no_two = board.invert(two)
    lower_right = board.either(no_two, board.either(odd, four))
    low_pair = board.both(two, odd)
    not_seven = board.gate("nand", low_pair, four)
    bottom = board.both(top, not_seven)
    even = board.invert(odd)
    lower_left = board.both(even, board.either(two, no_four))
    top_pair = board.gate("nor", two, odd)
    upper_left = board.any([top_pair, board.both(four, not_seven), eight])
    middle_base = board.both(board.either(two, four), not_seven)
    middle = board.either(eight, middle_base)
    return [top, upper_right, lower_right, bottom, lower_left, upper_left, middle]


def digit(board, name, word, visible):
    """显隐线单独控制每个数位，避免空位被读成零"""
    board.section = name
    parts = decode(board, word)
    for index, segment in enumerate("abcdefg"):
        board.outputs[name + "_" + segment] = board.both(visible, parts[index])


def display(board, engine, result):
    """上行显示原算式，下行显示带负号的结果，除零时单独点亮错误标志"""
    board.section = "display"
    for name, word in (("left", engine.left), ("right", engine.right)):
        digit(board, name + "Units", word[:BITS], name + "Present")
        digit(board, name + "Tens", word[BITS:], name + "Full")
    board.section = "answer"
    valid = board.both("finished", board.invert(engine.error))
    remainder = board.both(engine.separate, valid)
    visible = engine.separate
    for place in range(RESULT_DIGITS - 1, -1, -1):
        word = result[place * BITS:(place + 1) * BITS]
        board.section = "show" + str(place)
        if place == 0:
            visible = valid
        else:
            visible = board.either(visible, board.any(word))
            if place == 2:
                visible = board.either(visible, engine.angle)
        digit(board, "out" + str(place), word, board.both(valid, visible))
    board.section = "symbols"
    # 负号复用最高有效位左侧那扇空窗的中横，个位数和两位数都不会留下空档
    negative = board.both(valid, engine.negative)
    tens = board.any(result[BITS:BITS * 2])
    join(board, "out2", "g", board.both(negative, tens))
    join(board, "out1", "g", board.both(negative, board.invert(tens)))
    board.outputs["decimal"] = board.both(valid, engine.angle)
    board.outputs["remainder"] = remainder
    board.outputs["equal"] = valid
    board.outputs["busy"] = board.both("started", board.invert("finished"))
    board.outputs["error"] = board.both("finished", engine.error)
    join(board, "out0", "adefg", board.outputs["error"])
    # 前置函数占用算式左侧的两扇灯窗，最后一个字母由符号屏补齐
    join(board, "leftTens", "acdfg", "sine")
    join(board, "leftUnits", "bc", "sine")
    join(board, "leftTens", "adef", "cosine")
    join(board, "leftUnits", "cdeg", "cosine")


def join(board, window, strokes, signal):
    """附加笔画只通过或门接入原译码器，不能反向点亮同组的其他灯"""
    for stroke in strokes:
        key = window + "_" + stroke
        board.outputs[key] = board.either(board.outputs[key], signal)
