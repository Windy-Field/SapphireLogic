"""读带机、谐振界植物、动物和机械共用的像素工具"""
import random
import struct
import zlib


def chunk(name, body):
    """PNG 的每段都保存长度、名称、内容和校验值"""
    length = struct.pack(">I", len(body))
    checksum = struct.pack(">I", zlib.crc32(name + body))
    return length + name + body + checksum


class Tile:
    """在一张方格纸上画矩形，坐标以像素为单位"""

    def __init__(self, base, size=32):
        """空白颜色使用透明像素，方便物品图标留边"""
        self.size = size
        self.pixels = []
        for row in range(size):
            self.pixels.append([base] * size)

    def rect(self, left, top, width, height, paint):
        """矩形向右和向下展开"""
        for y in range(top, top + height):
            for x in range(left, left + width):
                self.pixels[y][x] = paint

    def ridge(self, x, y, width, height, face, light, shade):
        """上边和左边受光，另一侧压暗一格"""
        self.rect(x, y, width, height, shade)
        self.rect(x, y, width - 1, height - 1, light)
        self.rect(x + 1, y + 1, width - 2, height - 2, face)

    def encode(self, noise=9):
        """保留像素边界，少量色差让金属面更接近周围方块"""
        randomizer = random.Random(38)
        lines = bytearray()
        for row in self.pixels:
            lines.append(0)
            for color in row:
                if not color:
                    lines.extend(bytes(4))
                    continue
                shade = randomizer.randint(-noise, noise)
                for channel in bytes.fromhex(color):
                    lines.append(max(0, min(255, channel + shade)))
                lines.append(255)
        header = struct.pack(">IIBBBBB", self.size, self.size, 8, 6, 0, 0, 0)
        png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
        return png + chunk(b"IDAT", zlib.compress(lines)) + chunk(b"IEND", b"")
