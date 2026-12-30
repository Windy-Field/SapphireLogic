"""双高炉与拱顶锻场的屋架、风道和铸造机械"""
import math

from buildings.masonry import COPPER, GOLD, GREEN, LIGHT, TEAL
from buildings.timber import CHAIN, HANGING, stair

BASE = "deepslate_tiles"
STONE = "polished_blackstone_bricks"
CAP = "waxed_chiseled_copper"
EDGE = "waxed_weathered_cut_copper"
SCREEN = "waxed_exposed_copper_grate"
JAW_BEAM = 11


def finish(site, vault):
    """主廊的屋面分别采用尖拱彩窗和露天吊车梁，四角共享相同的外墙"""
    for side in (-1, 1):
        entry_tower(site, side)
        gantry(site, side)
        smelter(site, side)
    if vault:
        canopy(site)
    else:
        cranes(site)
    crest(site, vault)
    galleries(site)
    back_wall(site)


def entry_tower(site, side):
    """入口两侧层层内收，柱间嵌入亮窗和铜肋"""
    x = 21 * side
    site.box((x - 2, 0, 20), (x + 2, 3, 24), BASE)
    site.box((x - 1, 4, 21), (x + 1, 11, 23), "tuff_bricks")
    for offset in (-2, 2):
        site.pillar(x + offset, 23, 3, 10, "polished_basalt")
        for y in (4, 8, 10):
            site.put(x + offset, y, 23, CAP)
    for height in (5, 9, 11):
        site.box((x - 2, height, 20), (x + 2, height, 24), EDGE)
    site.pillar(x, 23, 6, 8, LIGHT)
    site.pillar(x, 24, 6, 8, "cyan_stained_glass")
    site.box((x - 2, 12, 20), (x + 2, 12, 24), GREEN)
    site.box((x - 1, 13, 21), (x + 1, 13, 23), COPPER)
    site.put(x, 14, 22, LIGHT)
    site.put(x, 15, 22, "amethyst_cluster")
    for z in (21, 22, 23):
        site.put(18 * side, 4, z, "waxed_weathered_cut_copper_slab")
    site.put(18 * side, 3, 22, HANGING)


def gantry(site, side):
    """外廊立柱托着桁架，突出地面的矮墙能挡住骑士冲锋"""
    x = 23 * side
    for row in (-16, -8, 0, 8, 16):
        site.box((x - 1, 1, row - 1), (x + 1, 4, row + 1), STONE)
        site.pillar(x, row, 5, 12, "polished_basalt")
        for height in (4, 7, 10):
            site.put(x, height, row, CAP)
        for offset in (-1, 1):
            site.pillar(x, row + offset, 8, 11, EDGE)
            site.put(x, 11, row + 2 * offset, GREEN)
        site.pillar(21 * side, row, 2, 4, "chiseled_tuff_bricks")
        site.put(21 * side, 5, row, CAP)
        site.put(21 * side, 6, row, "waxed_copper_lantern")
    for row in range(-19, 21):
        site.put(x, 11, row, STONE)
        for offset in range(-2, 3):
            height = 14 - abs(offset)
            material = GREEN
            if offset < 0:
                material = stair(EDGE, "east")
            if offset > 0:
                material = stair(EDGE, "west")
            site.put(x + offset, height, row, material)
        if row in (-12, -4, 4, 12):
            site.pillar(x, row, 8, 10, CHAIN)
            site.put(x, 7, row, HANGING)
    for row in (-12, -4, 4, 12):
        site.pillar(side * 25, row, 2, 7, "waxed_weathered_cut_copper")
        site.put(side * 25, 8, row, COPPER)
        site.put(side * 25, 9, row, "lightning_rod[facing=up]")


def smelter(site, side):
    """高炉正面用百叶铜格栅透出炉火，背面的排烟管一直通到屋脊"""
    x = side * 22
    site.box((x - 2, -1, -25), (x + 2, 10, -20), STONE)
    for band in (3, 8, 10):
        site.box((x - 2, band, -25), (x + 2, band, -20), GOLD)
    for offset in (-1, 0, 1):
        site.pillar(x + offset, -21, 4, 7, "shroomlight")
        site.pillar(x + offset, -20, 4, 7, SCREEN)
        site.pillar(x + offset, -25, 4, 7, "polished_basalt")
    for height in range(11, 26):
        material = "polished_basalt"
        if height in (11, 15, 20, 24, 25):
            material = COPPER
        site.box((x - 1, height, -24), (x + 1, height, -22), material)
    site.pillar(x, -23, 11, 25, "shroomlight")
    for height in (13, 17, 18):
        site.put(x, height, -22, SCREEN)
    site.box((x - 2, 26, -25), (x + 2, 26, -21), "waxed_weathered_cut_copper_slab")
    site.put(x, 26, -23, SCREEN)


def canopy(site):
    """五道拱肋托起分色玻璃，天窗的两块菱形和地上的铜环上下相对"""
    for z in range(-18, 19):
        rib = z in (-18, -9, 0, 9, 18)
        for x in range(-22, 23):
            height = 13 + round(11 * math.sqrt(1 - (x / 22) ** 2))
            glass = "cyan_stained_glass"
            distance = abs(x) + abs(abs(z) - 9)
            if distance <= 7:
                glass = "light_blue_stained_glass"
            if distance == 7 or abs(x) == 13:
                glass = GREEN
            if distance in (0, 1, 2, 6) or x == 0:
                glass = "orange_stained_glass"
            if rib:
                site.pillar(x, z, height - 1, height, EDGE)
                if x % 4 == 0:
                    site.put(x, height, z, CAP)
                if abs(x) == 21:
                    site.pillar(x, z, 13, height - 1, STONE)
            else:
                site.put(x, height, z, glass)
        if abs(z) == 9:
            chandelier(site, z, 21)


def chandelier(site, row, height):
    """悬在菱形光井正上方的铜环灯，四周灯盏由短链连接"""
    for step in range(-4, 5):
        for side in (-1, 1):
            z = row + side * (4 - abs(step))
            site.put(step, height - 4, z, COPPER)
    for x, z in ((0, row - 4), (0, row + 4), (4, row), (-4, row)):
        anchor = height + 1
        if x == 0:
            # 前后两条挂链固定在天窗上，左右两条固定在低一格的拱肋上
            anchor = height + 2
        site.pillar(x, z, height - 3, anchor, CHAIN)
        site.put(x, height - 5, z, HANGING)
    site.pillar(0, row, height - 6, height + 2, CHAIN)
    site.put(0, height - 7, row, LIGHT)
    site.put(0, height - 8, row, "amethyst_cluster[facing=down]")


def cranes(site):
    """露天版横梁之间留出天空，两座马蹄形吊钳分列在两块光井上方"""
    for row in (-9, 9):
        site.box((-23, 13, row), (23, 13, row), STONE)
        site.box((-23, 16, row), (23, 16, row), GREEN)
        for x in range(-22, 23):
            height = 13 + abs(x % 6 - 3)
            site.put(x, height, row, COPPER)
            if x % 6 == 0:
                site.put(x, 13, row, CAP)
            if abs(x) in (7, 14, 20):
                site.pillar(x, row, 10, 12, CHAIN)
                site.put(x, 9, row, HANGING)
        # 夹钳下方留满六格净空，保证骑士冲过光井时头盔不会碰到晶尖
        for x in (-3, 3):
            site.pillar(x, row, JAW_BEAM + 1, 12, CHAIN)
            site.put(x, JAW_BEAM - 1, row, CAP)
            site.put(x, JAW_BEAM - 2, row, LIGHT)
            site.put(x, JAW_BEAM - 3, row, "amethyst_cluster[facing=down]")
        site.box((-3, JAW_BEAM, row), (3, JAW_BEAM, row), COPPER)
    for x in (-3, 3):
        site.box((x, 15, -9), (x, 15, 9), GREEN)
        site.box((x, 16, -9), (x, 16, 9), "waxed_weathered_cut_copper_slab")


def galleries(site):
    """回廊两端做收边，隔一段留出能躲到后面的石屏风"""
    for side in (-1, 1):
        for row in (-16, -8, 0, 8, 16):
            x = side * 23
            for offset in (-1, 1):
                site.pillar(x + offset, row, 7, 10, GREEN)
                site.put(x + offset, 6, row, CAP)
                site.put(x + offset, 5, row, HANGING)
        for row in (-15, 0, 15):
            x = side * 8
            site.pillar(x, row, 2, 4, "tuff_bricks")
            site.put(x, 5, row, CAP)
            site.put(x, 6, row, "waxed_oxidized_copper_lantern")
        for row in range(-17, 18):
            if row % 8 in (3, 4, 5):
                site.put(26 * side, 2, row, COPPER)
                site.pillar(26 * side, row, 3, 6, "cyan_stained_glass")
                site.put(26 * side, 7, row, EDGE)


def back_wall(site):
    """刻度窗围住后墙，两侧的支柱让开朝向场内的按钮"""
    for x in range(-20, 21):
        site.pillar(x, -26, 2, 8, STONE)
        site.put(x, 9, -26, GREEN)
        if abs(x) % 7 in (2, 3, 4, 5):
            site.pillar(x, -26, 4, 7, "orange_stained_glass")
            site.put(x, 8, -26, CAP)
        if abs(x) % 7 == 0:
            site.pillar(x, -26, 2, 11, EDGE)
            site.put(x, 12, -26, LIGHT)
            site.put(x, 13, -26, "waxed_cut_copper_slab")
    for x in (-14, 0, 14):
        for offset in (-4, 4):
            site.pillar(x + offset, -22, 2, 6, STONE)
            site.put(x + offset, 5, -22, CAP)
        site.box((x - 5, 7, -22), (x + 5, 7, -22), EDGE)
        site.put(x, 6, -22, HANGING)


def crest(site, vault):
    """大门外沿挂着与塔盾相同的铜质闪电，三个拱洞留出不同进场方向"""
    for x in (-21, -8, 8, 21):
        site.pillar(x, 22, 2, 12, STONE)
        for y in (3, 6, 9, 12):
            site.put(x, y, 22, CAP)
        site.put(x, 13, 22, GREEN)
    for center, radius in ((-15, 6), (0, 8), (15, 6)):
        for offset in range(-radius, radius + 1):
            height = 9 + round(5 * math.sqrt(1 - (offset / radius) ** 2))
            x = center + offset
            site.pillar(x, 22, height - 2, height, GREEN)
            site.put(x, height - 2, 23, COPPER)
            site.put(x, height + 1, 22, "waxed_oxidized_cut_copper_slab")
        for direction in (-1, 1):
            x = center + direction * 4
            site.pillar(x, 22, 9, 10, CHAIN)
            site.put(x, 8, 22, HANGING)
    core = "orange_stained_glass"
    if vault:
        core = "light_blue_stained_glass"
    for row in range(9):
        width = min(4, 8 - row)
        for x in range(-width, width + 1):
            surface = TEAL
            if abs(x) == width or row == 0:
                surface = COPPER
            site.put(x, 17 - row, 23, surface)
    for x, height in ((1, 16), (0, 15), (-1, 14), (0, 14), (1, 14), (0, 13), (-1, 12)):
        site.put(x, height, 23, LIGHT)
        site.put(x, height, 24, core)
