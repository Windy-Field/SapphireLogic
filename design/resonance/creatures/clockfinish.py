"""两位守卫与发条兵共用的铜甲、暗钢与蓝晶纹理，色格位置与模型里的 Blocks 对应"""
import random
import struct
import zlib

from pipeline.pixels import chunk

CAST = (
    "eed9a3", "fff3cc", "deaa66", "d8904e",
    "b26133", "de8d50", "78392b", "f3aa7e",
    "392a29", "192844", "111827", "080d18",
    "102b70", "1d63aa", "258cc8", "5ce4fa",
    "c96635", "ffb365", "813b27", "45252a",
    "27766d", "58c6b4", "123e44", "215d5e",
    "ee620e", "f1ab38", "fff6a0", "efcf81",
    "8359a0", "cba3e9", "392554", "ffd55d"
)
LIGHTNING = 31
OPEN = {12: "064ec0", 13: "138cef", 14: "54dcff", 15: "ddffff", 21: "90f9ed", 23: "65ecff",
        LIGHTNING: "a2ffff"}
# 一块铜板从上沿向下逐渐转暗，两条细高光之间留出深色铆接缝
COPPER = (16, 17, 18, 19, 20, 22, 25)
PATINA = (20, 22)
GRAIN = (16, 8, 1, -3, -8, -13, -18, -28)
SHINE = (2, 8, 17, 4, -9, -17, -8, -4)


def tint(index, x, y, noise):
    """金属面保留锻打纹和包浆，透明晶石的亮面集中在偏左一侧"""
    # 盾面闪电要像同一条嵌丝，横竖笔画都不用铜甲的随机锻纹
    if index == LIGHTNING:
        return 0
    if index in COPPER:
        change = GRAIN[y % 8] + SHINE[x % 8] // 2 + noise
        if index in PATINA and (x * 3 + y * 7) % 23 < 2:
            change = change + 18
        if x % 13 == 0 and y % 9 == 1:
            change = change + 22
        return change
    if 12 <= index <= 15:
        return SHINE[(x + y // 3) % 8] + noise
    return noise // 2


def atlas(opened):
    """两张图使用同一份纹理分布，开启时只有晶石与导光槽的颜色发生变化"""
    colors = []
    for index, name in enumerate(CAST):
        if opened:
            name = OPEN.get(index, name)
        colors.append(bytes.fromhex(name))
    generator = random.Random(31415)
    rows = bytearray()
    for row in range(256):
        rows.append(0)
        for column in range(256):
            index = row // 32 * 4 + column // 64
            shade = tint(index, column % 64, row % 32, generator.randint(-9, 9))
            for value in colors[index]:
                rows.append(max(0, min(255, value + shade)))
    header = struct.pack(">IIBBBBB", 256, 256, 8, 2, 0, 0, 0)
    signature = b"\x89PNG\r\n\x1a\n"
    return signature + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


def write(pack, folder):
    """两位守卫共用这两张金属材质，其他物种继续使用原来的色表"""
    pack.files[folder + "clockwork.png"] = atlas(False)
    pack.files[folder + "clockwork_open.png"] = atlas(True)
