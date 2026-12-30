"""钟庭的象牙色大钟、双钟楼和两侧回廊。所有机关都留在地面层"""
import math

from buildings.masonry import COPPER, GLASS, GREEN, LAMP, LIGHT, RIM, TEAL, TRIM
from buildings.timber import CHAIN, HANGING, stair

STONE = "tuff_bricks"
PAVEMENT = "polished_tuff"
DARK = "deepslate_tiles"
BAND = "waxed_weathered_cut_copper"
CAP = "waxed_chiseled_copper"
GRATE = "waxed_oxidized_copper_grate"
BASE = "chiseled_tuff_bricks"
PALE = "calcite"
GLOW = "ochre_froglight"
GOLD = "waxed_exposed_cut_copper"
SLAB = "waxed_cut_copper_slab"
TIP = "waxed_lightning_rod[facing=up]"
CLOCK_ROW = -22
CLOCK_HEIGHT = 22
DIAL_RADIUS = 10
TOWER = 19
GALLERY = 23
HOURS = 12
# 从墙内向正面传递信号，朝北的尾端接拉杆，朝南的前端接蓝晶灯
INPUT = "sapphirelogic:signal_post[route=north_south,mode=blue_in,first=true,power=0]"
OUTPUT = "sapphirelogic:signal_post[route=north_south,mode=blue_out,first=false,power=0]"
SWITCH = "sapphirelogic:sapphire_lever[face=wall,facing=south,powered=false]"


def clock(site, ground):
    """大钟由两座八角高塔托住，表盘镶入双层铜环，背面给十二套传动机构留出深度"""
    for side in (-1, 1):
        shaft(site, side * 10, CLOCK_ROW, ground, 16)
        shaft(site, side * 7, CLOCK_ROW, ground, 12)
    for x in range(-14, 15):
        for rise in range(-14, 15):
            distance = math.hypot(x, rise)
            if distance <= 13.6:
                face(site, x, rise, distance)
    for hour in range(HOURS):
        mark(site, hour)
    dial_center(site)
    weights(site)
    crest(site)


def face(site, x, rise, distance):
    """从外到内依次是铜瓦檐、金属包边、深色时标环和方解石表盘"""
    y = CLOCK_HEIGHT + rise
    row = CLOCK_ROW
    site.put(x, y, row - 3, TEAL)
    site.put(x, y, row - 2, DARK)
    site.put(x, y, row - 1, STONE)
    site.put(x, y, row, PALE)
    if distance > 12.6:
        site.put(x, y, row, TEAL)
        site.put(x, y, row + 1, GREEN)
        site.put(x, y, row + 2, BAND)
    elif distance > 11.65:
        site.put(x, y, row, BAND)
        site.put(x, y, row + 1, COPPER)
        site.put(x, y, row + 2, GOLD)
        site.put(x, y, row + 3, COPPER)
    elif distance > 9:
        site.put(x, y, row, DARK)
    elif distance > 8.35:
        site.put(x, y, row, GOLD)
    elif distance < 2.5:
        site.put(x, y, row, TEAL)
    elif abs(distance - 5.6) < 0.42:
        site.put(x, y, row, "smooth_quartz")
    elif x == 0 or rise == 0 or abs(x) == abs(rise):
        site.put(x, y, row, "quartz_bricks")
    if abs(x) == abs(rise) or min(abs(x), abs(rise)) == 0:
        site.put(x, y, row - 4, GOLD)


def mark(site, hour):
    """每个时标有一盏真正的蓝晶灯，控制杆和灯之间只经过正对的两根接线柱"""
    angle = hour * math.tau / HOURS
    row = CLOCK_ROW
    x = round(DIAL_RADIUS * math.sin(angle))
    y = CLOCK_HEIGHT + round(DIAL_RADIUS * math.cos(angle))
    site.put(x, y, row + 1, LAMP)
    site.put(x, y, row, OUTPUT)
    site.put(x, y, row - 1, INPUT)
    site.put(x, y, row - 2, SWITCH)
    site.put(x, y, row - 3, CAP)
    for east, up in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        site.put(x + east, y + up, row, CAP)
        site.put(x + east, y + up, row - 3, BAND)
    length = 8
    if hour % 3 == 0:
        length = 6
    for offset in range(length, 9):
        column = round(offset * math.sin(angle))
        height = CLOCK_HEIGHT + round(offset * math.cos(angle))
        site.put(column, height, row + 1, DARK)
    column = round(13 * math.sin(angle))
    height = CLOCK_HEIGHT + round(13 * math.cos(angle))
    site.put(column, height, row + 3, CAP)
    site.put(column, height, row + 2, GLOW)


def dial_center(site):
    """中心铜轴后方有一枚八辐星，正面留给战斗中亮起的指针"""
    row = CLOCK_ROW
    for side in (-1, 1):
        for offset in (1, 2, 3):
            site.put(side * offset, CLOCK_HEIGHT, row, BAND)
            site.put(0, CLOCK_HEIGHT + side * offset, row, BAND)
        for other in (-1, 1):
            for offset in (1, 2, 3):
                site.put(side * offset, CLOCK_HEIGHT + other * offset, row, GOLD)
            site.put(side, CLOCK_HEIGHT + other, row + 1, CAP)
    for offset in (-1, 1):
        site.put(offset, CLOCK_HEIGHT, row + 1, COPPER)
        site.put(0, CLOCK_HEIGHT + offset, row + 1, COPPER)
    site.put(0, CLOCK_HEIGHT, row + 1, LIGHT)
    site.put(0, CLOCK_HEIGHT, row + 2, GLASS)


def weights(site):
    """钟摆悬在三道拱门中央，外侧铜砝码沿两条链子垂下来"""
    row = CLOCK_ROW
    for x in range(-14, 15):
        site.put(x, 8, row, DARK)
        site.put(x, 9, row, BAND)
        site.put(x, 8, row + 1, COPPER)
        site.put(x, 8, row - 1, TEAL)
    for side in (-1, 1):
        for step in range(4):
            x = side * (6 - step)
            site.pillar(x, row, 5 + step, 8, TEAL)
            site.put(x, 5 + step, row + 1, CAP)
        for offset in (1, 4, 12):
            x = side * offset
            site.pillar(x, row, 5, 7, CHAIN)
            site.put(x, 4, row, CAP)
            if offset > 1:
                site.put(x, 3, row, GLOW)
                site.put(x, 2, row, "waxed_cut_copper_slab[type=top]")
    site.put(0, 4, row, LIGHT)
    site.put(0, 3, row, COPPER)
    site.put(0, 5, row, COPPER)
    site.put(0, 4, row + 1, "amethyst_cluster[facing=south]")


def crest(site):
    """高出大钟的双弧像两根音叉，拱顶中央吊着一颗蓝色棱晶"""
    row = CLOCK_ROW
    for side in (-1, 1):
        for offset in range(12):
            rise = round(6 * math.sin(offset * math.pi / 22))
            x = side * (12 - offset)
            y = CLOCK_HEIGHT + 13 + rise
            site.pillar(x, row, y - 1, y, GREEN)
            site.put(x, y - 1, row + 1, BAND)
            site.put(x, y, row + 1, COPPER)
            site.put(x, y + 1, row, SLAB)
            if offset in (2, 6, 10):
                bottom = CLOCK_HEIGHT + round(math.sqrt(13.6 ** 2 - x ** 2))
                site.pillar(x, row, bottom + 1, y - 2, GRATE)
                site.put(x, y, row + 2, LIGHT)
        site.pillar(12 * side, row, CLOCK_HEIGHT + 6, CLOCK_HEIGHT + 13, TEAL)
        site.pillar(12 * side, row + 1, CLOCK_HEIGHT + 7, CLOCK_HEIGHT + 14, CAP)
        site.put(12 * side, CLOCK_HEIGHT + 15, row + 1, TIP)
    site.pillar(0, row, 39, 41, CHAIN)
    site.put(0, 42, row, CAP)
    site.put(0, 43, row, TIP)
    site.put(0, 38, row, LIGHT)
    site.put(0, 38, row + 1, GLASS)
    site.put(0, 37, row, "amethyst_cluster[facing=down]")
    site.put(-1, 38, row, GLASS)
    site.put(1, 38, row, GLASS)


def towers(site, ground):
    """两座塔各有底层拱门、透光的长窗、悬钟和收尖的铜顶"""
    for side in (-1, 1):
        x = side * TOWER
        row = -20
        site.box((x - 5, ground, row - 5), (x + 5, 1, row + 5), DARK)
        for height in (2, 10, 22, 30):
            stage(site, x, row, height)
        for east in (-3, 3):
            for south in (-3, 3):
                shaft(site, x + east, row + south, 2, 10)
                tower_pier(site, x + east, row + south)
        windows(site, x, row)
        bell(site, x, row, 29)
        spire(site, x, row, 31, 5)
        # 探到表盘两侧的铜肋将钟楼连成整体
        for height in (11, 29):
            for step in range(5):
                column = side * (12 + step)
                bottom = height - min(step, 3)
                site.pillar(column, -22, bottom, height, TEAL)
                site.put(column, bottom, -21, COPPER)
                site.put(column, height, -21, CAP)
                site.put(column, height + 1, -21, SLAB)
        for offset in (-4, 4):
            site.pillar(x + offset, row - 4, 31, 33, GOLD)
            site.put(x + offset, 34, row - 4, LIGHT)
            site.put(x + offset, 35, row - 4, TIP)
            site.pillar(x + offset, row + 4, 31, 33, GOLD)
            site.put(x + offset, 34, row + 4, LIGHT)
            site.put(x + offset, 35, row + 4, TIP)


def stage(site, x, row, height):
    """塔身每层的挑台比石柱多伸一格，八角处用灯和铜块收边"""
    for east in range(-5, 6):
        for south in range(-5, 6):
            distance = abs(east) + abs(south)
            if distance > 8:
                continue
            edge = max(abs(east), abs(south)) == 5 or distance == 8
            material = GREEN
            if edge:
                material = COPPER
            site.put(x + east, height, row + south, material)
            if edge and height > 2:
                site.put(x + east, height - 1, row + south, DARK)
                if east == 0 or south == 0:
                    site.put(x + east, height - 1, row + south, GLOW)


def tower_pier(site, x, row):
    """铜箍把一束细石柱束在一起，长窗两侧留出凹凸的阴影"""
    for y in range(11, 30):
        site.put(x, y, row, "quartz_pillar")
        if y <= 21:
            for side in (-1, 1):
                site.put(x + side, y, row, STONE)
                site.put(x, y, row + side, PALE)
    for y in (11, 12, 20, 21, 23, 28, 29):
        site.box((x - 1, y, row - 1), (x + 1, y, row + 1), BAND)
        for side in (-1, 1):
            site.put(x + side, y, row, CAP)
            site.put(x, y, row + side, CAP)


def windows(site, x, row):
    """四面窄长窗用白石勾边，夜间塔内的光从玻璃后透出"""
    for side in (-1, 1):
        for offset in range(-2, 3):
            top = 21 - abs(offset)
            material = GLASS
            if abs(offset) == 2:
                material = TRIM
            site.pillar(x + offset, row + 3 * side, 12, top, material)
            site.pillar(x + 3 * side, row + offset, 12, top, material)
            site.pillar(x + offset, row + 3 * side, top + 1, 21, TEAL)
            site.pillar(x + 3 * side, row + offset, top + 1, 21, TEAL)
        for y in (12, 16, 20):
            site.put(x, y, row + 4 * side, CAP)
            site.put(x + 4 * side, y, row, CAP)
        site.pillar(x, row + side * 4, 13, 15, GRATE)
        site.pillar(x + side * 4, row, 13, 15, GRATE)
    site.pillar(x, row, 11, 21, LIGHT)
    site.pillar(x, row, 6, 9, CHAIN)
    site.put(x, 5, row, HANGING)


def spire(site, x, row, y, radius):
    """八角屋面下宽上窄。压脊铜条贯穿各层，一直收到塔尖的蓝晶顶针"""
    for step in range(radius + 1):
        width = radius - step
        base = y + step * 3
        for east in range(-width, width + 1):
            for south in range(-width, width + 1):
                distance = abs(east) + abs(south)
                if distance > width + width // 2:
                    continue
                edge = max(abs(east), abs(south)) == width or distance == width + width // 2
                if not edge:
                    continue
                material = GREEN
                if east == 0 or south == 0:
                    material = BAND
                site.pillar(x + east, row + south, base, base + 2, material)
                site.put(x + east, base, row + south, TEAL)
                if east == 0 or south == 0:
                    site.put(x + east, base, row + south, CAP)
        if width > 1:
            for side in (-1, 1):
                site.put(x + side * width, base + 1, row, LIGHT)
                site.put(x, base + 1, row + side * width, LIGHT)
    summit = y + radius * 3 + 3
    site.put(x, summit, row, GLOW)
    site.put(x, summit + 1, row, GLASS)
    site.put(x, summit + 2, row, TIP)


def bell(site, x, z, top):
    """钟口外翻，中央钟舌用暖光和铜帽与两根悬链隔开"""
    site.put(x, top, z, CHAIN)
    site.put(x, top - 1, z, CAP)
    site.box((x - 1, top - 2, z - 1), (x + 1, top - 2, z + 1), GOLD)
    site.box((x - 1, top - 3, z - 1), (x + 1, top - 3, z + 1), "waxed_cut_copper_slab[type=top]")
    site.put(x, top - 3, z, GLOW)
    site.put(x, top - 4, z, "waxed_cut_copper_slab[type=top]")


def galleries(site, ground):
    """回廊分成上下两层，柱脚能挡住攻击，开敞的高窗从场中看得见天空"""
    for side in (-1, 1):
        x = side * GALLERY
        site.box((x - 3, ground, -15), (x + 3, 1, 18), STONE)
        for row in range(-15, 19):
            for offset in range(-2, 3):
                site.put(x + offset, 1, row, PAVEMENT)
        for row in (-15, -7, 1, 9, 17):
            shaft(site, x, row, ground, 10)
            site.put(x - side, 7, row, GLOW)
            site.put(x - 2 * side, 7, row, GRATE)
            site.pillar(x, row, 11, 18, "quartz_pillar")
            for offset in (-1, 1):
                site.pillar(x + offset, row, 11, 18, BAND)
            site.put(x - 2 * side, 13, row, CAP)
            site.put(x - 2 * side, 14, row, LIGHT)
            site.put(x - 2 * side, 15, row, CAP)
        for middle in (-11, -3, 5, 13):
            arch(site, x, middle)
            high_arch(site, x, middle)
        gallery_roof(site, x)
        gatehouse(site, side * 15, 20, ground)
        buttress(site, side)


def high_arch(site, x, middle):
    """上层的小尖拱错开下层的悬灯，铜格栅在蓝玻璃窗两侧形成竖纹"""
    for leg in (-1, 1):
        for offset in range(4):
            row = middle + leg * offset
            bottom = 18 - offset
            site.pillar(x, row, bottom, 18, TEAL)
            site.put(x - 1, bottom, row, COPPER)
            site.put(x + 1, bottom, row, COPPER)
            if offset == 3:
                site.pillar(x, row, 12, 14, GRATE)
        site.pillar(x, middle + leg * 2, 12, 15, GLASS)
    site.pillar(x, middle, 15, 17, CHAIN)
    site.put(x, 14, middle, GLOW)
    site.put(x, 13, middle, "amethyst_cluster[facing=down]")


def buttress(site, side):
    """入口角楼以斜撑和吊链连到侧廊，正门上方不架横梁，给大钟留出视线"""
    for step in range(9):
        x = (15 + step) * side
        y = 13 + round(6 * math.sin(step * math.pi / 8))
        site.pillar(x, 17, y - 2, y, TEAL)
        site.put(x, y, 18, COPPER)
        site.put(x, y + 1, 17, SLAB)
        if step in (3, 5):
            site.pillar(x, 17, 12, y - 3, CHAIN)
            site.put(x, 11, 17, HANGING)


def shaft(site, x, z, ground, height):
    """宽柱脚提供掩体，收窄后的柱身让玩家仍能从后排看见巨像的摆锤"""
    site.box((x - 1, ground, z - 1), (x + 1, 2, z + 1), DARK)
    site.box((x - 1, 3, z - 1), (x + 1, 3, z + 1), BASE)
    site.pillar(x, z, 4, height - 1, PALE)
    for step in (-1, 1):
        site.pillar(x + step, z, 4, height - 2, "quartz_pillar")
        site.pillar(x, z + step, 4, height - 2, "quartz_pillar")
    for y in (4, height - 1):
        site.box((x - 1, y, z - 1), (x + 1, y, z + 1), GOLD)
    site.box((x - 1, height, z - 1), (x + 1, height, z + 1), RIM)


def slim_pier(site, x, z, bottom, top):
    """钟楼立柱用双铜箍标出楼层，转角处留出一格宽的透光缝"""
    site.pillar(x, z, bottom, top, "quartz_pillar")
    for y in (bottom, 8, 9, 10, 16, 17, 18, top):
        if bottom <= y <= top:
            site.put(x, y, z, CAP)


def arch(site, x, row):
    """倒置铜阶形成拱肩，灯笼从拱顶的脊梁下垂"""
    for side in (-1, 1):
        facing = "north"
        if side > 0:
            facing = "south"
        for step in (1, 2, 3):
            z = row + side * (4 - step)
            site.pillar(x, z, 6 + step, 10, TEAL)
            site.put(x, 5 + step, z, stair(BAND, facing, True))
            site.put(x - 1, 6 + step, z, COPPER)
            site.put(x + 1, 6 + step, z, COPPER)
    site.put(x, 10, row, CAP)
    site.pillar(x, row, 7, 9, CHAIN)
    site.put(x, 6, row, HANGING)


def gallery_roof(site, x):
    """双层铜瓦廊檐的两端略向上翘，在柱子上方再立小尖塔"""
    for row in range(-16, 19):
        for offset in range(-3, 4):
            column = x + offset
            height = 22 - abs(offset)
            if row in (-16, 18):
                height = height + 1
            site.put(column, 10, row, TEAL)
            site.put(column, 11, row, BAND)
            site.put(column, height - 1, row, TEAL)
            if offset == 0:
                site.put(column, height, row, BAND)
                site.put(column, height + 1, row, SLAB)
            else:
                facing = "east"
                if offset > 0:
                    facing = "west"
                site.put(column, height, row, stair(GREEN, facing))
            if abs(offset) == 3 and row % 4 == 1:
                site.put(column, height - 1, row, CAP)
    for row in (-15, -7, 1, 9, 17):
        site.box((x - 1, 18, row - 1), (x + 1, 21, row + 1), GREEN)
        site.put(x, 23, row, CAP)
        site.put(x, 24, row, LIGHT)
        site.put(x, 25, row, TIP)


def gatehouse(site, x, z, ground):
    """前庭小塔和后方主塔的高度错开，跨进门时不会遮住巨像的头冠"""
    site.box((x - 4, ground, z - 4), (x + 4, 1, z + 4), DARK)
    site.box((x - 3, 1, z - 3), (x + 3, 1, z + 3), PAVEMENT)
    for side in (-3, 3):
        for depth in (-3, 3):
            slim_pier(site, x + side, z + depth, 2, 12)
            site.put(x + side, 11, z + depth, CAP)
            site.put(x + side, 12, z + depth, GLOW)
    site.box((x - 4, 13, z - 4), (x + 4, 13, z + 4), TEAL)
    site.box((x - 3, 14, z - 3), (x + 3, 14, z + 3), BAND)
    bell(site, x, z, 12)
    spire(site, x, z, 15, 3)
