"""给原版村民骨架绘制职业服装，脸、鼻子、手、鞋和动作都跟随资源包"""
import struct
import zlib

from pipeline.manifest import NAMESPACE
from pipeline.pixels import chunk

SIZE = 64


class Outfit:
    """一套工作服由衣色、肩巾、徽记、帽带和可选帽檐组成"""

    def __init__(self, dark, cloth, trim, light, motif, band, brim=0):
        """颜色从深到浅，徽记对应前襟的六格针脚"""
        self.colors = [dark, cloth, trim, light]
        self.motif = motif
        self.band = band
        self.brim = brim


PATTERNS = {
    "miller": Outfit("754630", "b47745", "f1d59a", "fff5db",
                      ["......", ".##.#.", "##.###", "######", ".####.", "......"],
                      ["33333333", "32332323", "22222222"]),
    "clockmaker": Outfit("17283d", "294668", "c06e40", "ffe282",
                          [".####.", "#..#.#", "#..#.#", "#..###", "#....#", ".####."],
                          ["11111111", "22022022", "23211232", "22011022"]),
    "field_farmer": Outfit("493224", "4f713d", "cb923c", "ffe080",
                           ["..#...", "#.#.#.", ".###..", "#.#.#.", ".###..", "..#..."],
                           ["32323232", "22222222", "00111100"], 3),
    "river_fisher": Outfit("123650", "187a83", "70cfc4", "f6d396",
                           ["......", "..##.#", "#.####", "####.#", "..##..", "......"],
                           ["11111111", "22222222", "01010101"], 1),
    "indigo_weaver": Outfit("37204f", "68418e", "c48ac9", "e7c8ed",
                             ["######", ".#..#.", ".####.", ".####.", ".#..#.", "######"],
                             ["22122122", "31311313", "13133131", "01011010"])
}


class Cloth:
    """在现有模型的纹理区上落色，不创建会相互穿过的额外几何体"""

    def __init__(self, outfit):
        """未绘制的像素保持全透明"""
        self.style = outfit
        self.pixels = bytearray(SIZE * SIZE * 4)

    def coat(self):
        """前后衣襟共用腰带，前襟绣职业标志，后背只保留两条背带"""
        for row in range(20):
            for column in range(28):
                color = 1
                if column in (0, 5, 6, 13, 14, 19, 20, 27):
                    color = 0
                if row <= 2 or row == 18:
                    color = 2
                if row in (3, 10, 19):
                    color = 0
                if row == 9:
                    color = 2
                if row <= 8 and column in (7, 12, 21, 26):
                    color = 2
                if 7 <= column <= 12 and 11 <= row <= 16:
                    if self.style.motif[row - 11][column - 7] == "#":
                        color = 3
                self.stitch(column, row + 44, color)
        for x in range(6, 14):
            for y in range(38, 44):
                self.stitch(x, y, 1)
        for x in (9, 10):
            self.stitch(x, 53, 3)
            self.stitch(x, 54, 3)

    def sleeves(self):
        """左右臂使用原版镜像坐标，交握的手不着色"""
        for x in range(44, 60):
            for y in range(26, 34):
                color = 1
                if y in (26, 31, 33):
                    color = 0
                if y in (27, 32):
                    color = 2
                self.stitch(x, y, color)
        # 交叠的袖口只覆盖两端，正中仍能看到原版双手
        for y in range(42, 46):
            for x in range(44, 52):
                if x in (44, 51):
                    self.stitch(x, y, 1)
                if x in (45, 50):
                    self.stitch(x, y, 2)
        for y in range(22, 26):
            for x in range(48, 56):
                self.stitch(x, y, 1)

    def hat(self):
        """帽带只占上额，帽檐内圈留空，避开眉眼和鼻梁"""
        for x in range(40, 48):
            for y in range(8):
                self.stitch(x, y, int(self.style.band[0][x - 40]))
        for y in range(len(self.style.band)):
            row = self.style.band[y]
            for x in range(32):
                self.stitch(32 + x, 8 + y, int(row[x % 8]))
        if self.style.brim == 0:
            return
        size = 4 + self.style.brim
        for x in range(16):
            for y in range(16):
                distance = max(abs(x - 7.5), abs(y - 7.5))
                if distance < 4 or distance >= size:
                    continue
                # 正面和背面都向内收一格，低头时帽沿不会盖住整张脸
                if abs(y - 7.5) > 5.5 and abs(x - 7.5) <= 5.5:
                    continue
                color = 2
                if distance >= size - 1:
                    color = 0
                elif (x + y) % 4 == 0:
                    color = 3
                self.stitch(31 + x, 48 + y, color)
                self.stitch(48 + x, 48 + y, color)

    def stitch(self, x, y, color):
        """重复的明暗细节让布面有织纹，渲染时不随时间闪烁"""
        offset = (y * SIZE + x) * 4
        tone = bytes.fromhex(self.style.colors[color])
        shade = (x * 17 + y * 11 + x * y) % 15 - 7
        for index in range(3):
            self.pixels[offset + index] = max(0, min(255, tone[index] + shade))
        self.pixels[offset + 3] = 255

    def encode(self):
        """输出与原版村民材质尺寸一致的透明 PNG"""
        rows = bytearray()
        width = SIZE * 4
        for y in range(SIZE):
            rows.append(0)
            rows.extend(self.pixels[y * width:(y + 1) * width])
        header = struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0)
        png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
        return png + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


def uniforms(pack):
    """同一份底衣输出两次，睡眠版不带帽饰，避免宽帽檐穿入床头"""
    for resident in pack.species:
        if resident.model == "MerchantModels":
            folder = f"assets/{NAMESPACE}/textures/entity/apron/"
            texture = Cloth(PATTERNS[resident.path])
            texture.coat()
            texture.sleeves()
            pack.files[folder + resident.path + "_rest.png"] = texture.encode()
            texture.hat()
            pack.files[folder + resident.path + ".png"] = texture.encode()
