"""报务员的铸钢、旧铜、瓷漆与蓝晶。色块位置和模型共用的 Blocks 表一致"""
import random

from pipeline.pixels import Tile

SIZE = 512
TILE_WIDTH = SIZE // 4
TILE_HEIGHT = SIZE // 8
FINISH = (
    "d2b48a", "fff0ca", "cb9262", "b46639",
    "9a4429", "ff7648", "702f26", "ff142b",
    "473139", "29364b", "121c2b", "080f19",
    "123f6a", "127a9c", "24c3d1", "9bf9f7",
    "c56336", "f3a95c", "833d29", "522d2b",
    "297875", "70cfb2", "17384a", "36605c",
    "f16621", "f7a43a", "fff8bb", "efd098",
    "540b1c", "bfd0c5", "455965", "fecc66"
)
EXPOSED = {12: "104988", 13: "168dc5", 14: "47e5fb", 15: "e8ffff", 21: "83f9d5"}
# 夜里只给灯丝、晶尖和电解液补光，不在铜壳上覆盖一层白光
LIGHTS = {
    5: "ff6743", 7: "ff071b", 13: "126894", 14: "21afc1", 15: "91f6ed",
    26: "ffd47f", 28: "3e0611", 31: "e7983d"
}
GLASS = (12, 13, 14, 15, 26, 31)
PAINT = (20, 21, 22, 23)
COPPER = (4, 5, 6, 16, 17, 18, 19)
ROLL = (16, 7, 2, 0, -1, -4, -7, -9, -3, 1, 0, -5, -11, -13, -18, -23)
GLINT = (1, 7, 15, 32, 12, -4, -16, -21, -12, -3, 4, 6)


def grain(index, column, row, randomizer):
    """晶石留斜高光，机壳有成片的铸纹，边缘偶尔露出铜色底漆"""
    noise = randomizer.randint(-8, 8)
    if index in GLASS:
        return GLINT[(column + row // 2) % len(GLINT)] + noise // 2
    band = ROLL[row % len(ROLL)]
    shine = GLINT[(column // 2 + row // 7) % len(GLINT)]
    if index in COPPER:
        if row % 17 == 9 and column % 13 < 4:
            return -24 + noise
        return band + shine // 2 + noise
    if index in PAINT:
        patch = (column // 3 + row // 2 * 11) % 17
        if patch == 4:
            return 14 + noise
        return band // 2 + shine // 3 + noise
    return band // 3 + noise // 2


def shade(color, amount):
    """给同一小块金属的三条颜色通道增加相同的明暗差"""
    channels = bytearray()
    for channel in bytes.fromhex(color):
        channels.append(max(0, min(255, channel + amount)))
    return channels.hex()


def atlas(exposed):
    """贴图分辨率为模型标尺的两倍，缝隙和铆钉边缘能保留完整的像素"""
    image = Tile(None, SIZE)
    generator = random.Random(3720)
    for index, color in enumerate(FINISH):
        if exposed:
            color = EXPOSED.get(index, color)
        left = index % 4 * TILE_WIDTH
        top = index // 4 * TILE_HEIGHT
        shades = {}
        for row in range(TILE_HEIGHT):
            for column in range(TILE_WIDTH):
                amount = grain(index, column, row, generator)
                if amount not in shades:
                    shades[amount] = shade(color, amount)
                image.pixels[top + row][left + column] = shades[amount]
    return image.encode(0)


def lights():
    """发光图与机壳使用同一组坐标，其余像素保留透明"""
    image = Tile(None, SIZE)
    for index, color in LIGHTS.items():
        left = index % 4 * TILE_WIDTH
        top = index // 4 * TILE_HEIGHT
        for row in range(TILE_HEIGHT):
            for column in range(TILE_WIDTH):
                brightness = GLINT[(column + row // 2) % len(GLINT)]
                image.pixels[top + row][left + column] = shade(color, brightness)
    return image.encode(0)


def write(pack, folder):
    """普通铜甲、开甲和灯光都只供报务员使用"""
    pack.files[folder + "listener.png"] = atlas(False)
    pack.files[folder + "listener_open.png"] = atlas(True)
    pack.files[folder + "listener_lights.png"] = lights()
