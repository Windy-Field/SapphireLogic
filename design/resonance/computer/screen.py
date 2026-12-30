"""潮汐数码屏。十位、个位、行号和停机标记全部由实体门和粉线驱动"""
from computer.netlist import Pixel

FACE = 14
BASE = 7
DECK = 12
TENS = -4
UNITS = 4
INDICATOR = 10
CROWN = 20
SPARE = (TENS - 1, TENS, TENS + 1)
HORIZONTAL = {"a": 8, "g": 4, "d": 0}
VERTICAL = {"b": (2, 6), "c": (2, 2), "e": (-2, 2), "f": (-2, 6)}


def connect_display(board):
    """寄存器输出先转十进制，再接入两块灯窗，取指和停机沿用原信号"""
    decoder = Decoder(board)
    decoder.decimal()
    digits(board, "left", TENS, decoder.left())
    digits(board, "right", UNITS, decoder.right())
    for row in range(4):
        index = str(row)
        signal = "select" + index
        strip(board, "leftRow" + index, -INDICATOR, 16 - 3 * row, signal)
        strip(board, "rightRow" + index, INDICATOR, 16 - 3 * row, signal)
    # 十位只用 0 和 1，中横预留三盏无接线的灯，让两个窗的布局相同
    for x in SPARE:
        board.reserved_space.add((x, BASE + 4, FACE - 1))
    jewel(board, "star", 0, CROWN, "done")
    # 给两根铜柱留出落脚的位置
    for side in (-1, 1):
        for height in range(4):
            board.reserved_space.add((side * 12, height, FACE + 2))
    # 看屏幕的一侧留空，线可以贴地穿过下方或从屏幕后面进入
    for x in range(-14, 15):
        for z in range(FACE, 33):
            for height in range(4, CROWN + 2):
                board.reserved_space.add((x, height, z))


class Decoder:
    """在主板上方接入一块只读译码板。每次调用 gate 都新增一只实物门"""

    def __init__(self, board):
        """接收主板，在上层布置显示逻辑"""
        self.board = board

    def decimal(self):
        """四位数达到十时，个位减十，只有最低位始终保持不变"""
        high = self.gate("or", "highPair", -20, -23, "south", "acc4", "acc2")
        self.ten = self.gate("and", "tens", -20, -17, "south", "acc8", high)
        self.zero = self.gate("not", "noTens", -14, -17, "east", self.ten)
        self.eight = self.gate("and", "unit8", -7, -17, "south", "acc8", self.zero)
        low_half = self.gate("not", "lowHalf", 0, -23, "south", "acc8")
        keep = self.gate("or", "keepFour", 6, -23, "south", low_half, "acc2")
        self.four = self.gate("and", "unit4", 6, -17, "south", keep, "acc4")
        self.two = self.gate("xor", "unit2", 14, -17, "south", "acc2", self.ten)
        self.one = "acc1"

    def left(self):
        """十位只可能是零或一，两种数字都点亮右侧两笔"""
        right = self.gate("or", "leftEdge", -14, -7, "south", self.zero, self.ten)
        return {"a": self.zero, "b": right, "c": right, "d": self.zero, "e": self.zero, "f": self.zero}

    def right(self):
        """用十进制个位生成七条线。a 是顶横，顺时针到 f，g 是中横"""
        same = self.gate("xnor", "sameFourOne", -6, -10, "south", self.four, self.one)
        two_or_eight = self.gate("or", "twoOrEight", 0, -10, "south", self.eight, self.two)
        top = self.gate("or", "segmentA", -6, -3, "south", same, two_or_eight)
        no_four = self.gate("not", "noFour", 23, -17, "south", self.four)
        pair = self.gate("xnor", "sameTwoOne", 21, -10, "south", self.two, self.one)
        upper_right = self.gate("or", "segmentB", 24, -2, "south", no_four, pair)
        no_two = self.gate("not", "noTwo", 29, -17, "south", self.two)
        odd_or_four = self.gate("or", "oddOrFour", 30, -10, "south", self.four, self.one)
        lower_right = self.gate("or", "segmentC", 30, -3, "south", no_two, odd_or_four)
        both = self.gate("and", "lastPair", 8, -10, "south", self.two, self.one)
        # 只有数字 7 点亮上横却不点亮下横
        not_seven = self.gate("nand", "notSeven", 8, -3, "south", both, self.four)
        bottom = self.gate("and", "segmentD", 10, 4, "south", top, not_seven)
        even = self.gate("not", "even", 17, -3, "south", self.one)
        left_base = self.gate("or", "leftBase", 23, 4, "south", self.two, no_four)
        lower_left = self.gate("and", "segmentE", 17, 4, "south", left_base, even)
        double_zero = self.gate("nor", "doubleZero", -13, -1, "south", self.two, self.one)
        four_group = self.gate("and", "fourGroup", 0, -3, "south", self.four, not_seven)
        upper_base = self.gate("or", "upperBase", -7, 4, "south", double_zero, four_group)
        upper_left = self.gate("or", "segmentF", -14, 6, "south", upper_base, self.eight)
        middle_pair = self.gate("or", "middlePair", 14, -10, "south", self.two, self.four)
        center_base = self.gate("and", "centerBase", 2, 4, "south", middle_pair, not_seven)
        center = self.gate("or", "segmentG", -20, 3, "south", self.eight, center_base)
        return {"a": top, "b": upper_right, "c": lower_right, "d": bottom,
                "e": lower_left, "f": upper_left, "g": center}

    def gate(self, kind, name, x, z, facing, first, second=None):
        """把门放到译码层，输入仍然直接使用原电路的信号名"""
        return self.board.gate(kind, name, x, z, facing, first, second, DECK)


def digits(board, side, center, signals):
    """把七段的标号换算为各自的灯位，十位没有中横"""
    for segment, offset in HORIZONTAL.items():
        if segment in signals:
            strip(board, side + segment, center, BASE + offset, signals[segment])
    for segment, offset in VERTICAL.items():
        vertical(board, side + segment, center + offset[0], BASE + offset[1], signals[segment])


def strip(board, name, x, y, signal):
    """横笔由三盏并列的灯组成，供电线绕到屏幕后面"""
    for index in range(3):
        east = x + index - 1
        lamp = (east, y, FACE)
        wire = (east, y, FACE - 1)
        board.add(Pixel(name + str(index), lamp, signal, wire))


def vertical(board, name, x, y, signal):
    """纵笔的上下两盏灯后退一格，三盏灯同时接触同一格蓝晶粉"""
    wire = (x, y, FACE - 1)
    board.add(Pixel(name + "0", (x, y + 1, FACE - 1), signal, wire))
    board.add(Pixel(name + "1", (x, y, FACE), signal, wire))
    board.add(Pixel(name + "2", (x, y - 1, FACE - 1), signal, wire))
    # 顶灯盖住了粉线，向后走的第一格必须同高
    for rise in (-1, 1):
        board.reserved_space.add((x, y + rise, FACE - 2))


def jewel(board, name, x, y, signal):
    """正中的停机星在竖笔两旁各加一盏灯"""
    vertical(board, name, x, y, signal)
    contact = (x, y, FACE - 1)
    board.add(Pixel(name + "3", (x - 1, y, FACE - 1), signal, contact))
    board.add(Pixel(name + "4", (x + 1, y, FACE - 1), signal, contact))
