"""生成基础版与完整版共用的绝缘盖板、物品和触电图标"""
from pathlib import Path
import sys

DESIGN = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(DESIGN))
from common.pixels import Tile

TEXTURES = DESIGN.parent / "src/main/resources/assets/sapphirelogic/textures"
PALETTE = {
    "#": "312831", "a": "7B4437", "b": "BE734C", "c": "F4B76C", "w": "FDE7BA",
    "e": "387B8E", "l": "73CED5", "g": "C6F5F7", "d": "215671", "y": "FFCB54",
    "s": "62B4CD", "t": "9AE2EC", "p": "EDFDFC", "o": "DF9057"
}


def plate():
    """玻璃中心留空，让下面真实的线形和明暗变化始终可见"""
    tile = Tile(None, 16)
    for side in (0, 14):
        tile.rect(side, 0, 2, 16, PALETTE["a"])
        tile.rect(0, side, 16, 2, PALETTE["a"])
        tile.rect(side, 0, 1, 16, PALETTE["b"])
        tile.rect(0, side, 16, 1, PALETTE["b"])
    for x in (0, 13):
        for y in (0, 13):
            tile.ridge(x, y, 3, 3, PALETTE["c"], PALETTE["w"], PALETTE["#"])
    for x, y in ((3, 5), (4, 4), (5, 3), (10, 12), (11, 11), (12, 10)):
        tile.rect(x, y, 1, 1, PALETTE["l"])
    return tile


def icon(lines, size):
    """按行读取色号，点号表示透明像素"""
    tile = Tile(None, size)
    for y, line in enumerate(lines):
        if len(line) != size:
            raise ValueError("图标行宽不符 " + line)
        for x, shade in enumerate(line):
            if shade != ".":
                tile.rect(x, y, 1, 1, PALETTE[shade])
    return tile


def write(name, tile):
    """保留原始像素尺寸，资源包可独立替换每张图标"""
    path = TEXTURES / (name + ".png")
    path.parent.mkdir(exist_ok=True)
    path.write_bytes(tile.encode(2))


def cover_icon():
    """背包里正对盖板，四角的铆钉和玻璃反光沿用地面模型的配色"""
    return icon([
        "................",
        ".##############.",
        ".#wcccccccccwc#.",
        ".#caddddddddac#.",
        ".#odsttgtttsea#.",
        ".#cdttgptttsea#.",
        ".#cdtgpttttsea#.",
        ".#cdgpttttlsea#.",
        ".#bdttttllgsea#.",
        ".#bdtttllggsea#.",
        ".#bdttllgglsea#.",
        ".#bdssssssssea#.",
        ".#caeeeeeeeeac#.",
        ".#wcbbbbbbbbwc#.",
        ".##############.",
        "................"
    ], 16)


def main():
    """分别绘制背包图标、地面盖板和触电图标"""
    bolt = icon([
        "..................", ".........ddddd....", "........dgggld....", ".......dgwwld.....",
        "......dgwcld......", ".....dgwyld.......", "....dgwyldddddd...", "...dgwyyyyyygld...",
        "...dlyyyyyygld....", "...dddddcygld.....", "......dcygld......", ".....dcygld.......",
        ".....dygld........", "....dgld..........", "....dld...........", "...ddd............",
        "..................", ".................."
    ], 18)
    write("item/insulating_cover", cover_icon())
    write("block/insulating_cover", plate())
    write("mob_effect/shock", bolt)


if __name__ == "__main__":
    main()
