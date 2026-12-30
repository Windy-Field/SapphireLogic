"""实体按钮、引线和两排蓝晶灯的坐标，所有按键都能在世界中拆下重接"""
from computer.screen import HORIZONTAL, VERTICAL

FACE = 10
TOP = -11
BOTTOM = -22
KEY_ROW = 33
KEY_HEIGHT = -15
WIRE_END = 30
KEYS = (
    ("key_add", "digit7", "digit8", "digit9", "key_multiply"),
    ("key_subtract", "digit4", "digit5", "digit6", "key_divide"),
    ("key_root", "digit1", "digit2", "digit3", "key_square"),
    ("key_sine", "clear", "digit0", "equals", "key_cosine")
)
KEY_TEXT = {
    "key_add": "+", "key_subtract": "−", "key_multiply": "×", "key_divide": "÷",
    "key_sine": "sin", "key_cosine": "cos",
    "key_square": "x²", "key_root": "√", "equals": "=", "clear": "C"
}
# 每个操作符也由灯组成，相同位置的灯共用或门
SYMBOLS = {
    "add": ("..#..", "..#..", "#####", "..#..", "..#.."),
    "subtract": (".....", ".....", "#####", ".....", "....."),
    "multiply": ("#...#", ".#.#.", "..#..", ".#.#.", "#...#"),
    "divide": (".....", "..#..", "#####", "..#..", "....."),
    "root": ("...##", "...#.", "..#..", "#.#..", ".#..."),
    "square": ("###..", "..#..", "###..", "#....", "###.."),
    "sine": (".....", ".###.", ".#.#.", ".#.#.", ".#.#."),
    "cosine": (".###.", ".#...", ".###.", "...#.", ".###.")
}
WINDOWS = {
    "leftTens": (-16, TOP), "leftUnits": (-9, TOP),
    "rightTens": (9, TOP), "rightUnits": (16, TOP),
    "out3": (-12, BOTTOM), "out2": (-5, BOTTOM),
    "out1": (5, BOTTOM), "out0": (12, BOTTOM)
}


class Panel:
    """灯位记录实际接触的粉线，墙上的蓝晶按钮从正下方各引出一根线"""

    def __init__(self, board):
        """先摆下固定部分，再让布线器连接背后的器件"""
        self.board = board
        self.buttons = {}
        self.lamps = {}
        self.tracks = {}
        self.housing = {}
        self.labels = {}
        self.keys()
        for name, position in WINDOWS.items():
            self.digit(name, position[0], position[1])
        self.symbols()
        self.indicators()

    def keys(self):
        """四层台阶错开引线高度，每根线先下降一段再进入接线间"""
        for row, names in enumerate(KEYS):
            height = KEY_HEIGHT - row
            front = KEY_ROW + row * 2
            for column, name in enumerate(names):
                if not name:
                    continue
                x = 2 * column - 4
                self.buttons[name] = (x, height, front)
                for z in range(front, WIRE_END - 1, -1):
                    y = height - 1 - (front - z)
                    self.track((x, y, z), name)
                base = "waxed_cut_copper"
                if name.startswith("digit"):
                    base = "polished_tuff"
                self.housing[(x, height, front - 1)] = base
                label = x - 1
                if x > 0:
                    label = x + 1
                self.housing[(label, height, front - 1)] = "dark_oak_planks"
                self.labels[(label, height, front)] = name

    def digit(self, name, x, y):
        """与上层主板共用七段字形和三盏灯一笔的尺寸"""
        for segment, offset in HORIZONTAL.items():
            self.horizontal(name + "_" + segment, x, y + offset)
        for segment, offset in VERTICAL.items():
            self.vertical(name + "_" + segment, x + offset[0], y + offset[1])

    def horizontal(self, label, x, y):
        """横向三盏灯共用同高度的一条短线"""
        for column in range(x - 1, x + 2):
            self.lamp(label, (column, y, FACE), (column, y, FACE - 1))

    def vertical(self, label, x, y):
        """竖向三盏灯共用一个接线点，上下两盏各后退一格"""
        contact = (x, y, FACE - 1)
        self.lamp(label, (x, y, FACE), contact)
        self.lamp(label, (x, y + 1, FACE - 1), contact)
        self.lamp(label, (x, y - 1, FACE - 1), contact)

    def symbols(self):
        """将运算符的固定灯形转成或门，游戏运行时没有绘字代码"""
        self.board.section = "symbols"
        for row in range(5):
            for column in range(5):
                sources = []
                for action, pattern in SYMBOLS.items():
                    if pattern[row][column] == "#":
                        sources.append(action)
                if sources:
                    name = "sign" + str(row) + str(column)
                    self.board.outputs[name] = self.board.any(sources)
                    self.point(name, column * 2 - 4, TOP + 8 - row * 2)

    def indicators(self):
        """负号紧挨数值，除法和开方用两盏竖灯分隔商与余数"""
        self.point("decimal", 0, BOTTOM)
        self.point("remainder", 0, BOTTOM + 2)
        self.point("remainder", 0, BOTTOM + 6)
        self.horizontal("equal", -18, BOTTOM + 2)
        self.horizontal("equal", -18, BOTTOM + 6)
        for x in (-21, 21):
            self.point("busy", x, TOP + 4)
            self.point("error", x, BOTTOM + 4)

    def point(self, label, x, y):
        """孤立的笔画从背后接入"""
        self.lamp(label, (x, y, FACE), (x, y, FACE - 1))

    def lamp(self, label, lamp, wire):
        """每盏灯只能属于一个笔画"""
        if lamp in self.lamps:
            raise ValueError("灯位重叠 " + str(lamp))
        self.lamps[lamp] = label
        self.track(wire, self.board.outputs[label])

    def track(self, point, source):
        """多个灯共享同一接头时，接头必须来自同一个输出"""
        if point in self.tracks and self.tracks[point] != source:
            raise ValueError("线路共用接头 " + str(point))
        self.tracks[point] = source
