"""铜叶坡地的铜梭工坊，主屋、卷筒和穿孔纸带都由原版方块搭建"""
from buildings.approach import FOOT, approach
from buildings.storage import cabinet
from buildings.timber import BASE, BEAM, CHAIN, EDGE, HANGING, PLASTER, POST, ROOF, WOOD
from buildings.timber import beam, stair
from pipeline.structure import Structure
from computer.inputs import PROGRAM
from treasure.survey import LOOM

PAPER = "smooth_quartz"
COPPER = "waxed_cut_copper"
WINDINGS = ("orange_terracotta", "acacia_planks", "stripped_acacia_log")


def loom_house():
    """两端各有一只铜线轴，中间的厂房可以从前后两面穿过"""
    site = Structure("loom_house")
    site.box((-13, 1, -6), (13, 11, 6), "air")
    site.box((-13, FOOT, -6), (13, 0, 6), BASE)
    site.box((-13, 1, -6), (13, 1, 6), "polished_andesite")
    site.box((-5, 1, -4), (5, 1, 5), WOOD)
    for side in (-1, 1):
        approach(site, 7 * side, 1, 3, side)
        for x in (-12, -9, -6, 6, 9, 12):
            site.pillar(x, side * 6, FOOT, 0, "tuff_bricks")
            site.put(x, 1, side * 6, "chiseled_tuff_bricks")
            if abs(x) == 9:
                site.put(x, 2, side * 6, "lantern")
    workshop(site)
    shed_roof(site)
    for x in (-9, 9):
        spool(site, x)
    furnish(site)
    cabinet(site, LOOM, "dark_oak_planks", "orange_wool", BEAM + "[axis=x]")
    return site


def workshop(site):
    """厂房正面通透，背后开两排高窗，木柱支起斜屋顶"""
    for x in range(-6, 7):
        height = 8 + (x + 6) // 3
        for z in (-5, 5):
            site.pillar(x, z, 7, height, PLASTER)
            site.put(x, height, z, BEAM)
            if x % 4 == 2:
                site.pillar(x, z, 7, height, POST)
            if x % 4 == 0:
                site.put(x, 8, z, "orange_stained_glass")
        if abs(x) > 1:
            site.pillar(x, -5, 2, 6, PLASTER)
            site.pillar(x, -5, 3, 5, "light_blue_stained_glass")
    for x in (-6, 6):
        for z in (-5, 0, 5):
            site.pillar(x, z, 2, 7, BEAM)
            site.put(x, 2, z, "tuff_bricks")
        beam(site, (x, 6, -6), (x, 6, 6))
    for z in (-5, 5):
        beam(site, (-6, 7, z), (6, 7, z))
        for x in (-5, 5):
            site.put(x, 6, z, POST)
            site.put(x, 5, z, HANGING)
    # 檐下纸带向中间下垂，穿孔的位置保留透光的深色玻璃
    for x in range(-5, 6):
        height = 5 + abs(x) // 3
        site.put(x, height, 6, PAPER)
        if x % 2 == 0:
            site.put(x, height, 6, "gray_stained_glass")
    for x in (-6, 6):
        site.put(x, 6, 6, COPPER)
        site.put(x, 5, 6, CHAIN)
        site.put(x, 4, 6, HANGING)


def shed_roof(site):
    """偏向一侧的锯齿屋面遮住厂房，较低的两片雨棚保护线轴"""
    for x in range(-7, 8):
        height = 9 + (x + 6) // 3
        beam(site, (x, height - 1, -7), (x, height - 1, 7))
        site.box((x, height, -7), (x, height, 7), ROOF)
        if (x + 6) % 3 == 2:
            site.box((x, height, -7), (x, height, 7), stair(ROOF, "east"))
        for z in (-7, 7):
            site.put(x, height, z, EDGE)
    for side in (-1, 1):
        facing = "west"
        if side < 0:
            facing = "east"
        for offset in range(7, 15):
            height = 11 - (offset - 7) // 3
            x = side * offset
            for z in range(-5, 6):
                site.put(x, height, z, ROOF)
                if z in (-5, 5):
                    site.put(x, height, z, stair(EDGE, facing))
            beam(site, (x, height - 1, -5), (x, height - 1, 5))
        for z in (-4, 4):
            site.pillar(side * 13, z, 2, 8, POST)


def spool(site, center):
    """将两圈有轮辐的盘片夹在绕线两端，留出中心轴和外圈之间的阴影"""
    for offset in range(-3, 4):
        for rise in range(-3, 4):
            radius = offset * offset + rise * rise
            if radius > 12:
                continue
            x = center + offset
            y = 5 + rise
            if radius <= 8:
                for z in range(-3, 4):
                    site.put(x, y, z, WINDINGS[(z + 3) % 3])
            for z in (-4, 4):
                if radius >= 8:
                    site.put(x, y, z, EDGE)
                elif rise == 0 or offset == 0 or abs(rise) == abs(offset):
                    site.put(x, y, z, POST)
    beam(site, (center, 5, -5), (center, 5, 5))
    for z in (-5, 5):
        site.put(center, 5, z, "waxed_exposed_cut_copper")
        for offset in (-3, 3):
            site.put(center + offset, 5, z, COPPER)
            site.put(center, 5 + offset, z, COPPER)
        site.put(center, 1, z, "chiseled_tuff_bricks")


def furnish(site):
    """工作间可使用织布机和制图台，背墙按四行六列展示演算庭程序"""
    for x in (-4, -3):
        site.put(x, 2, 1, "loom[facing=south]")
    site.put(4, 2, 1, "cartography_table")
    site.put(3, 2, 1, "crafting_table")
    site.put(-5, 2, -3, "barrel[facing=up]")
    site.put(-5, 3, -3, "lantern")
    for row in range(4):
        for column in range(6):
            material = PAPER
            if PROGRAM[row][column] == "1":
                material = "blue_terracotta"
            site.put(column - 5, 6 - row, -4, material)
    site.pillar(3, -3, 6, 11, CHAIN)
    site.put(3, 5, -3, HANGING)
