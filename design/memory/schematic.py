"""生成存储板的四向端口图和双级锁存电路，坐标与界面像素一一对应"""
import struct
import zlib

from common.pixels import Tile, chunk

PANEL = "122b31"
GRID = "204147"
EDGE = "071820"
DATA = "64d6ff"
LIGHT = "d6faff"
RETURN = "58c5b3"
CLOCK = "ffc35e"
RESET = "ff8977"


class Drawing:
    """使用共用像素画工具，画布宽高与装配台上的实际显示尺寸相同"""

    def __init__(self, width, height):
        """底纹使用等距暗点，线条和器件留出对比"""
        self.width = width
        self.height = height
        self.tile = Tile(PANEL, width)
        for top in range(4, height, 6):
            for left in range(4, width, 6):
                self.tile.rect(left, top, 1, 1, GRID)

    def trace(self, points, color):
        """只画水平和垂直线，所有拐角保持同样的粗细"""
        for index in range(1, len(points)):
            start = points[index - 1]
            end = points[index]
            left = min(start[0], end[0])
            top = min(start[1], end[1])
            width = abs(end[0] - start[0]) + 1
            height = abs(end[1] - start[1]) + 1
            if width > 1 and height > 1:
                raise ValueError("折线缺少转角")
            self.tile.rect(left, top, width, height, color)

    def node(self, left, top, color):
        """只有实心接点表示分支，跨线处不画接点"""
        self.tile.rect(left - 1, top - 1, 3, 3, color)
        self.tile.rect(left, top, 1, 1, LIGHT)

    def bubble(self, left, top, color):
        """空心圆表示反相"""
        self.tile.rect(left - 1, top - 1, 3, 3, color)
        self.tile.rect(left, top, 1, 1, EDGE)

    def save(self, path):
        """保留矩形画面的实际尺寸，避免界面缩放时同一条线忽粗忽细"""
        pixels = bytearray()
        for row in range(self.height):
            pixels.append(0)
            for color in self.tile.pixels[row]:
                pixels.extend(bytes.fromhex(color))
        header = struct.pack(">IIBBBBB", self.width, self.height, 8, 2, 0, 0, 0)
        png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
        png = png + chunk(b"IDAT", zlib.compress(pixels)) + chunk(b"IEND", b"")
        path.write_bytes(png)


def chip(tile):
    """晶片居中，四角的铜扣和蓝色切面对应用于放置的模型"""
    tile.ridge(36, 17, 32, 32, "253a51", "6b90a2", EDGE)
    tile.ridge(38, 19, 28, 28, "122039", "172839", "44657a")
    for left in (38, 63):
        for top in (19, 44):
            tile.ridge(left, top, 3, 3, "e89444", "ffdf90", "874120")
    # 由外到内逐层收窄晶体，保留两边对称的切角
    tile.rect(42, 25, 20, 16, "07182d")
    tile.rect(44, 23, 16, 20, "07182d")
    tile.rect(43, 26, 18, 14, "1e56a4")
    tile.rect(45, 24, 14, 18, "218af1")
    tile.rect(45, 24, 14, 2, "7de4ff")
    tile.rect(43, 26, 2, 12, "5ab9ff")
    tile.rect(45, 40, 14, 2, "143878")
    tile.rect(59, 28, 2, 12, "164293")
    tile.ridge(46, 27, 12, 12, "328fff", "bcfaff", "1d61d8")
    tile.rect(47, 28, 10, 4, "66dfff")
    tile.rect(47, 32, 5, 4, "4dbcff")
    tile.rect(48, 29, 4, 3, "f4ffff")
    tile.rect(52, 29, 2, 2, "b4ffff")
    tile.rect(55, 36, 2, 2, DATA)


def pinout(path):
    """预览图只画四个端口，中央晶体和金色脉冲对应玩家眼中的真实方向"""
    art = Drawing(104, 66)
    tile = art.tile
    # 上出下入，箭头都朝向机身正前方
    for top in (11, 51):
        tile.rect(51, top, 2, 5, DATA)
        tile.rect(49, top + 2, 6, 1, DATA)
        tile.rect(50, top + 1, 4, 1, DATA)
    tile.rect(48, 15, 8, 3, "2380c5")
    tile.rect(48, 48, 8, 3, "2380c5")
    # 左右信号线互不交叉，使用与实物相同的金色和珊瑚色
    tile.rect(25, 32, 11, 2, CLOCK)
    tile.rect(68, 32, 11, 2, RESET)
    tile.ridge(32, 29, 5, 8, "b87532", CLOCK, "804522")
    tile.ridge(67, 29, 5, 8, "c34c43", RESET, "8e3635")
    art.trace([(5, 45), (10, 45), (10, 40), (16, 40), (16, 45), (21, 45)], CLOCK)
    art.trace([(82, 45), (88, 45), (88, 40), (98, 40)], RESET)
    chip(tile)
    art.save(path)


def nand(tile, left, top):
    """与非门采用平直的输入边、弧形的输出边和空心反相圆"""
    tile.rect(left, top, 10, 13, LIGHT)
    tile.rect(left + 10, top + 1, 2, 11, LIGHT)
    tile.rect(left + 12, top + 3, 2, 7, LIGHT)
    tile.rect(left + 14, top + 5, 1, 3, LIGHT)
    tile.rect(left + 1, top + 1, 9, 11, "234954")
    tile.rect(left + 10, top + 2, 1, 9, "234954")
    tile.rect(left + 11, top + 4, 2, 5, "234954")
    tile.rect(left + 13, top + 5, 1, 3, "234954")
    tile.rect(left + 15, top + 5, 3, 3, LIGHT)
    tile.rect(left + 16, top + 6, 1, 1, EDGE)


def latch(art, left):
    """两个选通门接入交叉反馈的与非门对，反馈和正向信号使用不同颜色"""
    tile = art.tile
    # 同一条金色时钟支路控制上下两个选通门
    art.trace([(left - 8, 67), (left - 8, 31), (left, 31)], CLOCK)
    art.trace([(left - 8, 59), (left, 59)], CLOCK)
    art.node(left - 8, 59, CLOCK)
    # 上方选通门的结果同时送往锁存器和另一个选通门
    art.trace([(left + 18, 28), (left + 23, 28), (left + 23, 25), (left + 42, 25)], DATA)
    art.trace([(left + 23, 28), (left + 23, 41), (left - 3, 41), (left - 3, 53), (left, 53)], DATA)
    art.node(left + 23, 28, DATA)
    art.trace([(left + 18, 56), (left + 23, 56), (left + 23, 59), (left + 42, 59)], DATA)
    # 两条反馈线各走一条横槽，交叉处用深底留出跨线间隙
    art.trace([(left + 60, 56), (left + 70, 56), (left + 70, 37),
               (left + 36, 37), (left + 36, 31), (left + 42, 31)], RETURN)
    tile.rect(left + 63, 36, 5, 3, PANEL)
    art.trace([(left + 65, 28), (left + 65, 47), (left + 30, 47),
               (left + 30, 53), (left + 42, 53)], RETURN)
    art.trace([(left + 60, 28), (left + 65, 28)], DATA)
    art.node(left + 65, 28, DATA)
    for column in (left, left + 42):
        nand(tile, column, 22)
        nand(tile, column, 50)


def draw_schematic(path):
    """默认显示触点图，点原理图后用整个工作区显示两级锁存的数据通路"""
    pinout(path)
    art = Drawing(200, 88)
    tile = art.tile
    tile.ridge(0, 0, 200, 88, PANEL, "525859", "f3ffff")
    tile.rect(1, 1, 198, 1, EDGE)
    tile.rect(1, 1, 1, 86, EDGE)
    for left in (5, 192):
        for top in (5, 80):
            tile.ridge(left, top, 3, 3, "ba7834", CLOCK, "572e17")
    tile.rect(13, 17, 174, 1, "34525a")
    # 数据从 D 进入前级，前级输出只送到后级的数据端
    art.trace([(12, 25), (26, 25)], DATA)
    art.trace([(91, 28), (99, 28), (99, 25), (113, 25)], DATA)
    art.trace([(178, 28), (187, 28)], DATA)
    latch(art, 26)
    latch(art, 113)
    art.trace([(13, 71), (105, 71), (105, 67)], CLOCK)
    art.bubble(18, 68, CLOCK)
    tile.rect(18, 70, 1, 2, CLOCK)
    art.node(105, 71, CLOCK)
    art.save(path.with_name("memory_cell_logic.png"))
