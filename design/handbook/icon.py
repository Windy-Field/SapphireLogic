"""绘制蓝晶手册的物品动画。游戏只读取最终的 PNG 和原版动画元数据"""
import json
import math
from pathlib import Path
import struct
import sys
import zlib

PROJECT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(PROJECT / "design"))
from common.pixels import Tile, chunk

OUTPUT = PROJECT / "src/main/resources/assets/sapphirelogic/textures/item"
SIZE = 32
TURN = 16
CLOSED_TICKS = 22
OPEN_TICKS = 38
INK = "221C2C"
SPINE = "102440"
LEATHER = "143E68"
COVER = "185986"
TRIM = "2887AB"
GOLD = "D88334"
LIGHT = "FFCC68"
BINDING = "80482F"
SHADOW = "BA7949"
FOLD = "DCA65C"
PAPER = "F8D994"
PAGE = "FFE9AD"
GLOW = "FFFFDC"
TEXT = "A97841"
BLUE = "073B86"
GEM = "09ABFC"
GLASS = "8DFBFF"


def stone(tile, x, y):
    """蓝宝石的左上角留高光，镶边在缩成物品栏大小后仍然可见"""
    for row in range(-5, 6):
        span = 5 - abs(row)
        for col in range(-span, span + 1):
            edge = abs(col) + abs(row)
            color = GEM
            if edge == 5:
                color = BINDING
            elif edge == 4:
                color = LIGHT
            elif edge == 3:
                color = BLUE
            elif row > 0:
                color = COVER
            elif col < 0:
                color = GLASS
            tile.rect(x + col, y + row, 1, 1, color)
    tile.rect(x - 1, y - 1, 2, 1, GLOW)


def bookmark(tile, left, top):
    """在露出纸页的下边缘加一条有燕尾的蓝色书签"""
    for offset in range(5):
        height = 9 - abs(2 - abs(offset - 2))
        tile.rect(left + offset, top, 1, height, INK)
        if 0 < offset < 4:
            tile.rect(left + offset, top, 1, height - 1, TRIM)
    tile.rect(left + 1, top + 1, 1, 5, GLASS)


def opened():
    """摊开的纸张从书脊向外拱起，两侧比中间薄"""
    tile = Tile(None, SIZE)
    for col in range(SIZE):
        rim = min(col, 31 - col)
        fold = max(0, rim - 8) // 2
        top = 4 + fold + max(0, 5 - rim)
        bottom = 23 + fold + max(0, 5 - rim) // 2
        if rim == 0:
            tile.rect(col, 10, 1, 15, INK)
            continue
        tile.rect(col, top + 2, 1, bottom + 3 - top, INK)
        tile.rect(col, top + 3, 1, bottom + 1 - top, SPINE)
        tile.rect(col, top + 4, 1, bottom - 1 - top, COVER)
        tile.rect(col, bottom + 1, 1, 1, TRIM)
        if rim < 3:
            tile.rect(col, top + 3, 1, 2, GOLD)
            tile.rect(col, bottom + 1, 1, 2, GOLD)
            continue
        tile.rect(col, top, 1, bottom + 1 - top, INK)
        tile.rect(col, top + 1, 1, bottom - top - 1, SHADOW)
        tile.rect(col, top + 1, 1, bottom - top - 3, PAPER)
        tile.rect(col, top + 2, 1, bottom - top - 6, PAGE)
        tile.rect(col, top + 1, 1, 2, GLOW)
        tile.rect(col, bottom - 1, 1, 1, PAPER)
        if rim == 3 or rim == 14:
            tile.rect(col, top + 2, 1, bottom - top - 5, FOLD)
        if rim == 15:
            tile.rect(col, top + 1, 1, bottom - top - 3, BINDING)
    for row, length in ((10, 7), (13, 8), (16, 6), (19, 7)):
        for col in range(5, 5 + length):
            tile.rect(col, row + max(0, col - 8) // 2, 1, 1, TEXT)
    tile.rect(6, 7, 5, 1, GOLD)
    stone(tile, 23, 13)
    tile.rect(20, 20, 7, 1, TEXT)
    bookmark(tile, 8, 21)
    tile.rect(15, 25, 2, 2, LIGHT)
    return tile


def closed():
    """合拢后用深色书脊、铜包角和浅色切口区分封皮与书芯"""
    tile = Tile(None, SIZE)
    for col in range(18):
        top = 6 - col // 5
        bottom = 27 - col // 5
        tile.rect(col + 7, top, 1, bottom - top + 1, INK)
        tile.rect(col + 7, top + 1, 1, 18, LEATHER)
        tile.rect(col + 7, bottom - 2, 1, 2, COVER)
        if 2 <= col < 17:
            tile.rect(col + 7, bottom - 3, 1, 2, PAPER)
            tile.rect(col + 7, bottom - 3, 1, 1, GLOW)
        if 4 <= col < 17:
            tile.rect(col + 7, top + 1, 1, 16, COVER)
            tile.rect(col + 7, top + 1, 1, 1, TRIM)
            tile.rect(col + 7, bottom - 5, 1, 1, GOLD)
    tile.rect(7, 7, 1, 20, INK)
    tile.rect(8, 7, 3, 19, SPINE)
    tile.rect(9, 7, 1, 18, TRIM)
    for row in (8, 20):
        tile.rect(8, row, 3, 2, GOLD)
        tile.rect(8, row, 2, 1, LIGHT)
    for row in (4, 18):
        tile.rect(21, row, 3, 2, GOLD)
        tile.rect(22, row, 2, 1, LIGHT)
    tile.rect(24, 6, 1, 14, INK)
    stone(tile, 17, 13)
    bookmark(tile, 12, 22)
    return tile


def page(tile, spread, spine, width, angle, side):
    """按纸张到书脊的距离计算抬升高度，翻动时外侧纸角更高"""
    for x in range(width):
        column = int(x * 16 / width)
        source = 16 + column
        target = spine + x
        if side < 0:
            source = 15 - column
            target = spine - x - 1
        height = round(math.sin(angle) * (column / 4 + 1))
        for y in range(SIZE):
            color = spread.pixels[y][source]
            if color:
                tile.rect(target, max(0, y - height), 1, 1, color)


def frame(cover, spread, index):
    """封面绕书脊翻转，露出右页，再让左页落下"""
    if index == 0:
        return cover
    if index == TURN:
        return spread
    angle = math.pi * index / TURN
    reach = math.cos(angle)
    spine = 8 + round(8 * max(0, -reach))
    tile = Tile(None, SIZE)
    page(tile, spread, spine, 16, 0, 1)
    if reach > 0:
        width = max(1, round(18 * reach))
        for x in range(width):
            col = int(x * 18 / width)
            rise = round(3 * math.sin(angle) * col / 17)
            for y in range(SIZE):
                color = cover.pixels[y][7 + col]
                if color:
                    tile.rect(spine - 1 + x, y - rise, 1, 1, color)
    else:
        width = max(1, round(-16 * reach))
        page(tile, spread, spine, width, angle, -1)
    return tile


def strip(frames):
    """把完整的 RGBA 帧依次写到纵向图集，避免透明边缘与下一帧混色"""
    pixels = bytearray()
    for tile in frames:
        for row in tile.pixels:
            pixels.append(0)
            for color in row:
                if color:
                    pixels.extend(bytes.fromhex(color))
                    pixels.append(255)
                else:
                    pixels.extend(bytes(4))
    header = struct.pack(">IIBBBBB", SIZE, SIZE * len(frames), 8, 6, 0, 0, 0)
    image = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
    return image + chunk(b"IDAT", zlib.compress(pixels, 9)) + chunk(b"IEND", b"")


def create():
    """合书复用开书的反向帧，翻开后多停留一会儿"""
    front = closed()
    paper = opened()
    frames = []
    for index in range(TURN + 1):
        frames.append(frame(front, paper, index))
    order = [{"index": 0, "time": CLOSED_TICKS}]
    order.extend(range(1, TURN))
    order.append({"index": TURN, "time": OPEN_TICKS})
    order.extend(range(TURN - 1, 0, -1))
    metadata = {"animation": {"frametime": 1, "interpolate": False, "frames": order}}
    (OUTPUT / "handbook.png").write_bytes(strip(frames))
    text = json.dumps(metadata, ensure_ascii=False, indent=2)
    (OUTPUT / "handbook.png.mcmeta").write_text(text + "\n", encoding="utf-8")


if __name__ == "__main__":
    create()
