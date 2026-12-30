"""延时器的铜底板、档位刻字和物品栏沙漏，位置与 DelayModels 的读数窗对应"""
from pathlib import Path
import sys

DESIGN = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(DESIGN))
from common.pixels import Tile

TEXTURES = DESIGN.parent / "src/main/resources/assets/sapphirelogic/textures"
COPPER = ("B96544", "F7B977", "773931")
RIM = ("76412F", "CE8453", "301F26")
CRYSTAL = ("9262BA", "F0CBFF", "543E83")
INK = "FFE5A1"
DIAL = "18223A"
# 每个字宽三格、高五格，1 和接线柱的写法一致
DIGITS = {
    "0": ("111", "101", "101", "101", "111"),
    "1": ("010", "110", "010", "010", "111"),
    "2": ("111", "001", "111", "100", "111"),
    "3": ("111", "001", "111", "001", "111"),
    "4": ("101", "101", "111", "001", "001"),
    "5": ("111", "100", "111", "001", "111"),
    "6": ("111", "100", "111", "101", "111"),
    "7": ("111", "001", "010", "010", "010"),
    "8": ("111", "101", "111", "101", "111"),
    "9": ("111", "101", "111", "001", "111")
}


def rim(tile, left, top, width, height, metal):
    """沿铜边画出受光面和背光面"""
    tile.ridge(left, top, width, height, metal[0], metal[1], metal[2])


def surface():
    """正面蓝色触点使用单输入门的模型，背面用两道铜线标明输入"""
    tile = Tile("342333")
    rim(tile, 0, 0, 32, 32, RIM)
    rim(tile, 1, 1, 30, 30, COPPER)
    tile.ridge(3, 3, 26, 26, "302940", "271D2F", "EFAD68")
    for left in (2, 27):
        for top in (2, 27):
            tile.ridge(left, top, 3, 3, "DB904A", "FFE7A3", "713B2F")
    for left in (12, 18):
        rim(tile, left, 21, 3, 10, COPPER)
    for left in (2, 26):
        rim(tile, left, 11, 4, 10, CRYSTAL)
    # 箭头向输出触点收拢，旋转时从背面看仍能读数
    for step in range(4):
        tile.rect(14 - step, 4 + step, 4 + 2 * step, 1, "64DBFD")
    rim(tile, 5, 7, 22, 18, RIM)
    rim(tile, 6, 8, 20, 16, COPPER)
    tile.rect(7, 9, 18, 14, DIAL)
    rim(tile, 11, 27, 10, 4, COPPER)
    return tile


def marks():
    """每个窗口占十六乘十二个像素，个位数居中，十位数和个位数间留两列"""
    tile = Tile(DIAL, 64)
    for index in range(20):
        text = str(index + 1)
        left = index % 4 * 16 + 5
        if len(text) == 2:
            left = left - 4
        top = index // 4 * 12 + 1
        for digit in text:
            for row, bits in enumerate(DIGITS[digit]):
                for column, bit in enumerate(bits):
                    if bit == "1":
                        tile.rect(left + column * 2, top + row * 2, 2, 2, INK)
            left = left + 8
    return tile


def inventory():
    """背包里的板件尚未调档，中央用紫晶沙漏区分延时器和逻辑门"""
    tile = Tile(None, 16)
    rim(tile, 1, 1, 14, 14, RIM)
    rim(tile, 2, 2, 12, 12, COPPER)
    tile.rect(3, 3, 10, 10, DIAL)
    tile.ridge(6, 1, 4, 2, "3281D5", "82F4FF", "134989")
    rim(tile, 6, 13, 4, 2, COPPER)
    for top in (4, 11):
        tile.rect(4, top, 8, 1, INK)
    for row in range(3):
        width = 6 - row * 2
        tile.rect(5 + row, 5 + row, width, 1, CRYSTAL[0])
        tile.rect(5 + row, 10 - row, width, 1, CRYSTAL[0])
        tile.rect(5 + row, 5 + row, 1, 1, CRYSTAL[1])
        tile.rect(5 + row, 10 - row, 1, 1, CRYSTAL[1])
    tile.rect(6, 10, 4, 1, CRYSTAL[1])
    return tile


def main():
    """三张贴图均使用游戏内的原始像素尺寸"""
    (TEXTURES / "block/sapphire_delay.png").write_bytes(surface().encode(4))
    (TEXTURES / "block/sapphire_delay_marks.png").write_bytes(marks().encode(1))
    (TEXTURES / "item/sapphire_delay.png").write_bytes(inventory().encode(2))


if __name__ == "__main__":
    main()
