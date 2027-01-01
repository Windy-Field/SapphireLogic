"""从面部、毛皮、翅膀和背甲的色表生成模型专用的像素材质"""
import random
import struct
import zlib

from creatures import clockfinish, listener_finish
from pipeline.manifest import NAMESPACE
from pipeline.pixels import chunk

# 每行从左到右对应模型 Blocks 类的四个连续色号
COLORS = [
    "ffe4b6", "fff5d5", "ecba7b", "ed944f",
    "c16939", "eb9050", "93412d", "f9b398",
    "3e2930", "25305d", "192039", "100f21",
    "17318b", "2751c8", "338bec", "67ccdf",
    "d47648", "ffa769", "af5336", "653634",
    "328780", "60d5bd", "22646d", "1f696c",
    "ec9336", "ffc548", "fff69a", "ffda78",
    "725099", "bd9ce9", "433565", "302235"
]
BRIGHT = {12: "2855ff", 13: "179ffa", 14: "57efff", 15: "dcffff",
          23: "75ffff", 24: "ffad33", 25: "ffe970", 26: "ffffcd", 29: "e7d4ff"}


def coat(bright):
    """切换颜色时保留同一套随机斑点，避免背甲和毛发跳动"""
    palette = []
    for index in range(len(COLORS)):
        paint = COLORS[index]
        if bright:
            paint = BRIGHT.get(index, paint)
        palette.append(bytes.fromhex(paint))
    generator = random.Random(935)
    rows = bytearray()
    for y in range(256):
        rows.append(0)
        for x in range(256):
            tile = (y // 32) * 4 + x // 64
            shade = generator.choice([-13, -7, -4, 0, 0, 0, 4, 7, 11])
            for value in palette[tile]:
                rows.append(max(0, min(255, value + shade)))
    header = struct.pack(">IIBBBBB", 256, 256, 8, 2, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
    return png + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


def materials(pack):
    """两张小纹理供野生动物和怪物共用，可通过资源包替换"""
    folder = "assets/" + NAMESPACE + "/textures/entity/"
    pack.files[folder + "coat.png"] = coat(False)
    pack.files[folder + "bright.png"] = coat(True)
    clockfinish.write(pack, folder)
    listener_finish.write(pack, folder)
