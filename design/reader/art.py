"""读带机外壳、滚轮和纸带的像素材质"""
from common.pixels import Tile

DARK = "151727"
SLATE = "333242"
RIM = "555267"
COPPER = "c46436"
SHADE = "73361e"
SHINE = "f59355"
GOLD = "f8ba50"
INDIGO = "182950"
BLUE = "2851ae"
LIT = "3a9dff"
ICE = "94effc"
PAPER = "ffe7b0"
BROWN = "79442d"
TAN = "c48c52"


def shell(base):
    """四角包铜，铆钉和接缝在各个面上对齐"""
    face = Tile(DARK)
    face.ridge(0, 0, 32, 32, SLATE, RIM, DARK)
    face.ridge(3, 3, 26, 26, base, DARK, RIM)
    for x in (0, 26):
        for y in (0, 26):
            face.ridge(x, y, 6, 6, COPPER, SHINE, SHADE)
            face.ridge(x + 2, y + 2, 3, 3, GOLD, "ffde87", SHADE)
    return face


def timber():
    """两侧交替露出深色骨架和三层木条"""
    face = shell("2e2130")
    for y in (7, 14, 21):
        face.ridge(5, y, 22, 5, BROWN, TAN, "412321")
        face.rect(9, y + 2, 7, 1, "915132")
    for x in (6, 23):
        face.ridge(x, 5, 3, 22, SLATE, RIM, DARK)
    return face


def front(active):
    """正面只画一个信号灯，灯下的三枚箭头指示输出口"""
    face = shell(INDIGO)
    face.ridge(10, 7, 13, 13, SLATE, "6c6d81", DARK)
    face.ridge(12, 9, 9, 9, "1c3166", DARK, RIM)
    face.rect(13, 10, 7, 7, "203a88")
    face.rect(14, 11, 3, 2, BLUE)
    if active:
        face.rect(13, 10, 7, 7, LIT)
        face.rect(14, 11, 5, 5, ICE)
        face.rect(14, 11, 2, 2, "f0ffff")
        face.rect(18, 14, 2, 3, "3195ef")
    for x in (11, 15, 19):
        for offset in range(3):
            face.rect(x + offset, 21 + offset, 2, 1, ICE)
            face.rect(x + offset, 25 - offset, 2, 1, ICE)
    face.ridge(5, 12, 4, 8, RIM, "777283", DARK)
    face.ridge(6, 15, 3, 7, COPPER, GOLD, SHADE)
    for x in (7, 24):
        for y in (7, 23):
            face.rect(x, y, 2, 2, GOLD)
    face.rect(14, 29, 5, 3, BLUE)
    if active:
        face.rect(15, 29, 3, 3, ICE)
    return face


def deck(loaded):
    """八个浅色定位点只标位置，实时孔位显示在编辑界面"""
    face = shell("3f3d50")
    face.ridge(2, 9, 28, 14, "212331", DARK, RIM)
    if loaded:
        face.rect(4, 11, 24, 10, PAPER)
        for column in range(8):
            x = 5 + column * 3
            face.rect(x, 15, 2, 2, "bd8e56")
            face.rect(x, 12, 1, 1, TAN)
            face.rect(x, 19, 1, 1, TAN)
    else:
        for column in range(8):
            face.rect(5 + column * 3, 14, 2, 4, SLATE)
    for x in (3, 26):
        face.ridge(x, 8, 3, 16, GOLD, "ffdf84", BROWN)
    return face


def paper_icon():
    """居中的十六像素折叠纸带图标"""
    paper = Tile(None, 16)
    paper.ridge(4, 2, 9, 5, TAN, BROWN, SHADE)
    paper.ridge(2, 4, 12, 7, PAPER, "fff6da", SHADE)
    paper.ridge(3, 10, 9, 4, TAN, BROWN, SHADE)
    paper.rect(4, 10, 7, 2, PAPER)
    for x in (4, 7, 10):
        paper.rect(x, 6, 2, 2, DARK)
    paper.rect(10, 6, 1, 1, LIT)
    paper.rect(2, 9, 11, 1, "dfae70")
    return paper


def textures():
    """每个名字对应一个可单独替换的资源包文件"""
    return {
        "side": timber(), "off": front(False), "on": front(True),
        "bare": deck(False), "paper": deck(True),
        "back": shell(SLATE), "brass": Tile(GOLD, 16),
        "bronze": Tile(COPPER, 16), "cursor": Tile(BLUE, 16),
        "cursor_tip": Tile(ICE, 16)
    }
