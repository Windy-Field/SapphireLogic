"""演算庭北墙的算盘纪念碑，四枚算珠对称悬挂在楼廊之间"""
from buildings.timber import BEAM, CHAIN, EDGE, HANGING, POST, RIDGE, ROOF
from buildings.timber import beam, stair

AXIS = -40
POSTS = (-25, -13, 0, 13, 25)
RODS = (-18, -6, 6, 18)
COPPER = "waxed_cut_copper"
GOLDEN = "yellow_terracotta"
BRIGHT = "ochre_froglight"
PALE = "polished_diorite"
DARK = "polished_blackstone_bricks"
GLASS = "light_blue_stained_glass"
CYAN = "pearlescent_froglight"
DIGITS = {
    8: ("111", "101", "111", "101", "111"),
    4: ("101", "101", "111", "001", "001"),
    2: ("111", "001", "111", "100", "111"),
    1: ("010", "110", "010", "010", "111")
}


def abacus(site):
    """回廊托住整副算盘，横梁分开上下两档，两侧算珠抬起，中间两颗下落"""
    arcade(site)
    for x in (-26, 26):
        upright(site, x)
    for height in (9, 20, 31):
        crossbar(site, height)
    for x, weight in zip(RODS, DIGITS):
        rod(site, x, weight)
    eaves(site)
    crest(site)


def arcade(site):
    """五根粗石柱之间留出四条通路，靠云海一侧也能穿行"""
    for x in POSTS:
        site.box((x - 1, -1, AXIS - 2), (x + 1, 7, AXIS + 2), DARK)
        site.box((x - 2, 0, AXIS - 3), (x + 2, 1, AXIS + 3), "tuff_bricks")
        for z in (AXIS - 2, AXIS + 2):
            site.pillar(x, z, 2, 6, PALE)
            site.put(x, 6, z, COPPER)
        for side, facing in ((-1, "east"), (1, "west")):
            for depth in (1, 2, 3):
                center = x + (depth + 1) * side
                site.box((center, 4 + depth, AXIS - 2), (center, 7, AXIS + 2), "tuff_bricks")
                site.box((center, 3 + depth, AXIS - 2), (center, 3 + depth, AXIS + 2),
                         stair("polished_tuff", facing, True))
    site.box((-29, 8, AXIS - 3), (29, 8, AXIS + 3), BEAM)
    for x in RODS:
        site.pillar(x, AXIS, 6, 7, CHAIN)
        site.put(x, 5, AXIS, BRIGHT)
        site.put(x, 4, AXIS, HANGING)


def upright(site, x):
    """框柱前方的白色竖线和铜箍把跨度分成几段"""
    site.box((x - 1, 8, AXIS - 2), (x + 1, 32, AXIS + 2), BEAM)
    for z in (AXIS - 3, AXIS + 3):
        site.pillar(x, z, 9, 31, PALE)
        for height in (11, 18, 22, 29):
            site.box((x - 1, height, z), (x + 1, height, z), COPPER)
            site.put(x, height, z, BRIGHT)


def crossbar(site, height):
    """横木两侧加铜包边，中央细梁退后一格突出算珠"""
    depth = 2
    if height == 20:
        depth = 1
    for z in range(AXIS - depth, AXIS + depth + 1):
        beam(site, (-26, height, z), (26, height, z))
    for z in (AXIS - depth, AXIS + depth):
        for x in range(-24, 25):
            material = POST
            if x % 6 == 0:
                material = COPPER
            site.put(x, height, z, material)


def rod(site, x, weight):
    """每根木杆只挂一颗算珠，两边的珠子和中间的珠子各自成对"""
    site.pillar(x, AXIS, 10, 30, GOLDEN)
    for height in (10, 19, 21, 30):
        site.put(x, height, AXIS, COPPER)
    center = 15
    if abs(x) == RODS[-1]:
        center = 25
    for rise in range(-3, 4):
        for east in range(-4, 5):
            for south in range(-3, 4):
                radius = east * east * 0.6 + south * south + rise * rise
                if radius > 11:
                    continue
                material = "warped_planks"
                if radius >= 6:
                    material = "cyan_concrete"
                if abs(rise) == 3:
                    material = COPPER
                if rise == 0:
                    material = EDGE
                if abs(south) == 3:
                    material = CYAN
                site.put(x + east, center + rise, AXIS + south, material)
    # 算盘上方的数字使用方块绘制，远处也辨得出权值
    site.box((x - 3, 32, AXIS - 1), (x + 3, 38, AXIS + 1), RIDGE)
    glyph = DIGITS[weight]
    for row in range(len(glyph)):
        for column in range(3):
            if glyph[row][column] == "1":
                site.put(x - 1 + column, 37 - row, AXIS + 1, BRIGHT)


def eaves(site):
    """长屋顶两侧逐级出檐，沿立面排出四只透光的小阁窗"""
    for offset in range(-5, 6):
        level = 39 + (5 - abs(offset)) // 2
        z = AXIS + offset
        material = ROOF
        if abs(offset) % 2 == 1:
            facing = "south"
            if offset > 0:
                facing = "north"
            material = stair(EDGE, facing)
        beam(site, (-30, level - 1, z), (30, level - 1, z))
        site.box((-30, level, z), (30, level, z), material)
    for x in range(-24, 25, 12):
        site.box((x - 2, 32, AXIS), (x + 2, 39, AXIS), GLASS)
        for offset in (-2, 2):
            site.pillar(x + offset, AXIS + 1, 32, 38, POST)
        site.pillar(x, AXIS + 1, 32, 38, BEAM)
        site.put(x, 37, AXIS + 2, CHAIN)
        site.put(x, 36, AXIS + 2, HANGING)


def crest(site):
    """屋脊中央镶一枚空心菱形蓝窗，缩短塔刹以保留世界顶部的净空"""
    for y in range(40, 47):
        for x in range(-3, 4):
            radius = abs(x) + abs(y - 43)
            if radius == 3:
                site.box((x, y, AXIS - 1), (x, y, AXIS + 1), RIDGE)
                site.put(x, y, AXIS + 2, COPPER)
            if radius < 3:
                site.put(x, y, AXIS, GLASS)
    site.put(0, 43, AXIS, CYAN)
