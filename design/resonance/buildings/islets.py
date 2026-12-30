"""散落浮岛的两种外观，保留原岛的占地、地坪和柜位"""
import math

from buildings.masonry import GLASS, GREEN, LIGHT, TEAL, TRIM, crystal, island
from buildings.storage import cabinet, pocket
from treasure.expedition import NEEDLE, WILLOW

# 每层只写月牙左右两端的横坐标，厚度从中段向两端收窄
CRESCENT = (
    (-1, 1), (-2, 2), (-3, 0), (-4, -2), (-5, -2), (-5, -3), (-5, -3),
    (-5, -3), (-5, -3), (-5, -2), (-4, -2), (-3, 0), (-2, 2), (1, 3)
)
BOUGHS = ((5, 0, 10), (3, 4, 9), (-3, 4, 11), (-5, 0, 10), (-3, -4, 9), (3, -4, 11))
PINK = "cherry_leaves[persistent=true]"
PURPLE = "flowering_azalea_leaves[persistent=true]"
BARK = "cherry_log"


def crescent():
    """月牙外侧是浅色石脊，内侧透出蓝光，中间留出一颗独立的悬晶"""
    site = island("needle_crescent", 5, 5, 8)
    for index, span in enumerate(CRESCENT):
        height = index + 1
        left, right = span
        for column in range(left, right + 1):
            surface = TRIM
            if column == right:
                surface = GLASS
            site.put(column, height, 0, surface)
            if 2 <= height <= 12:
                site.put(column, height, -1, surface)
                site.put(column, height, 1, surface)
                if column == right:
                    site.put(column, height, 0, LIGHT)
    crystal(site, 2, 7, 0, 2, 4)
    for row in (-3, 3):
        site.put(-2, 0, row, TEAL)
        site.put(-2, 1, row, "amethyst_cluster")
    pocket(site, NEEDLE, TEAL)
    return site


def bloom():
    """六根樱木枝从树干向外伸展，伞状树冠下挂着高低错开的晶铃"""
    site = island("willow_bloom", 8, 8, 10)
    site.pillar(0, 0, 1, 13, BARK)
    for x, z, height in BOUGHS:
        bough(site, x, z, height)
    canopy(site, 0, 0, 13)
    for x, z in ((-2, 0), (2, 0), (0, -2)):
        site.put(x, 1, z, "moss_block")
        site.put(x, 2, z, "flowering_azalea")
    cabinet(site, WILLOW, GREEN, "stripped_cherry_log", "cherry_slab")
    return site


def bough(site, x, z, height):
    """主枝从树心逐格抬高，枝头的铜链向下吊住灯和紫水晶簇"""
    for step in range(1, 6):
        column = round(x * step / 5)
        row = round(z * step / 5)
        top = height - 5 + step
        site.pillar(column, row, top - 1, top, BARK)
    canopy(site, x, z, height)
    site.pillar(x, z, height - 4, height - 2, "waxed_copper_chain")
    site.put(x, height - 5, z, LIGHT)
    site.put(x, height - 6, z, "amethyst_cluster[facing=down]")


def canopy(site, x, z, height):
    """树冠中心隆起两格，外缘每隔几步垂下一簇枝叶"""
    for east in range(-3, 4):
        for south in range(-3, 4):
            distance = math.hypot(east, south)
            if distance > 3.15:
                continue
            column = x + east
            row = z + south
            bottom = height
            color = PINK
            if distance > 2.5 and (column + row * 2) % 3 == 0:
                bottom = height - 2
                color = PURPLE
            top = height + max(0, 2 - int(distance))
            site.pillar(column, row, bottom, top, color)
