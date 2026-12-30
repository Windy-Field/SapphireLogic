"""数字按钮、运算按钮与两个十进制移位寄存器"""
from computer.calculator.circuit import BITS, DIGITS, LOW

BINARY = ("add", "subtract", "multiply", "divide")
PREFIX = ("root", "sine", "cosine")
UNARY = ("square",) + PREFIX
ACTIONS = BINARY + UNARY
KEY_WIDTH = 2


def keyboard(board):
    """数字进入当前一侧，按运算符后再输入第二个数，清零键同时复位所有寄存器"""
    board.section = "keys"
    board.button("clear")
    board.button("equals")
    encoded, strobe = digit_keys(board)
    selecting, chosen = operation_keys(board, strobe)
    binary = board.any(BINARY)
    prefix = board.any(PREFIX)
    stored = board.either(binary, prefix)
    enters_right = board.either(selecting, stored)
    free = board.gate("nor", "started", "clear")
    board.section = "left"
    use_left = board.both(free, board.invert(enters_right))
    left, wrote_left = operand(board, "left", encoded, strobe, use_left)
    board.section = "right"
    use_right = board.both(free, enters_right)
    right, wrote_right = operand(board, "right", encoded, strobe, use_right)
    board.section = "keys"
    # 只有寄存器真的接收了新内容才重计等待时间，第三位和重复的运算符都不影响读数
    written = board.either(wrote_left, wrote_right)
    board.add("changed", "or", [written, chosen])
    pair = board.both(binary, "rightPresent")
    normal = board.both("leftPresent", board.either("square", pair))
    supplied = board.either(normal, board.both(prefix, "rightPresent"))
    start = board.both("equals", supplied)
    board.memory("started", "equals", start, "clear")
    return left, right


def digit_keys(board):
    """把十个按钮的短脉冲分送给 1、2、4、8 四根线，零只发写入脉冲"""
    digits = []
    for number in range(10):
        button = board.button("digit" + str(number))
        digits.append(board.edge(button, KEY_WIDTH))
    encoded = []
    for index in range(BITS):
        active = []
        for number, signal in enumerate(digits):
            if number & (1 << index):
                active.append(signal)
        encoded.append(merge(board, active, 5))
    return encoded, merge(board, digits, 4)


def merge(board, signals, levels):
    """将所有按键补齐到同一传播级数，避免快速重复按键时只收到部分数据位"""
    layer = list(signals)
    for depth in range(levels):
        next_layer = []
        for index in range(0, len(layer), 2):
            if index + 1 < len(layer):
                node = board.either(layer[index], layer[index + 1])
            else:
                # 单独的输入也要经过一只门，另一端空着相当于接零
                node = board.gate("or", layer[index], LOW)
            next_layer.append(node)
        layer = next_layer
    if len(layer) != 1:
        raise ValueError("按键编码层数不足")
    return layer[0]


def operation_keys(board, strobe):
    """八只运算键共用一次写入时钟，选好动作后保持到清零"""
    keys = []
    for name in ACTIONS:
        keys.append(board.button("key_" + name))
    pressed = board.any(keys)
    selected = board.any(ACTIONS)
    # 根号和三角函数在数字前按，其他动作等左边有数才能选，避免漏按一位就锁住键盘
    function = board.any(button_names(PREFIX))
    prefix = board.both(function, board.invert("leftPresent"))
    after = board.both(pressed, board.both("leftPresent", board.invert(function)))
    clock = board.both(board.either(prefix, after), board.invert(selected))
    for index, name in enumerate(ACTIONS):
        board.memory(name, keys[index], clock, "clear")
    # 运算符正在写入的几刻，先把下一枚数字引向右侧
    infix = board.any(button_names(BINARY))
    first = board.either("leftPresent", strobe)
    handover = board.either(prefix, board.both(infix, first))
    return board.both(handover, board.invert(selected)), clock


def button_names(operations):
    """从同一份动作清单找到指定的一组物理按键"""
    keys = []
    for name in operations:
        keys.append("key_" + name)
    return keys


def operand(board, prefix, encoded, strobe, selected):
    """一次上升沿只移动一位，第三次按键不会挤掉已经显示的十位"""
    word = board.group(prefix, BITS * DIGITS)
    present = prefix + "Present"
    full = prefix + "Full"
    allowed = board.both(selected, board.invert(full))
    clock = board.both(allowed, strobe)
    sources = list(encoded)
    sources.extend(word[:BITS])
    board.store(word, sources, clock, "clear")
    board.memory(present, clock, clock, "clear")
    board.memory(full, present, clock, "clear")
    return word, clock
