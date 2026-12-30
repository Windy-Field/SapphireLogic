"""两种独立的小浮岛，一座停靠气囊，另一座托住悬晶"""
import math

from buildings.approach import railings
from buildings.masonry import COPPER, DUST, GREEN, LAMP, LEVER, LIGHT, RIM, TEAL, TRIM
from buildings.masonry import crystal, island
from pipeline.inhabitants import Occupant
from pipeline.manifest import NAMESPACE
from buildings.ruins import arch
from buildings.storage import cabinet, pocket
from buildings.timber import BEAM, CHAIN, HANGING, POST, RAIL, WOOD, beam, stair
from treasure.expedition import DOCK, PRISM

# 从气囊下口到顶盖的各层半径。下端收得较慢，上端较圆
BALLOON = (2, 2, 3, 4, 4, 5, 5, 6, 6, 6, 6, 5, 5, 4, 3, 1)
PANELS = ("red_wool", "orange_wool", "white_wool", "orange_wool")
MOORINGS = (-3, 3)


def sky_dock(inhabited=False):
    """甲板沿中线留出登艇通道，靠后的一排货架藏在气囊投下的阴影里"""
    site = island("sky_dock", 9, 10, 12)
    site.box((-5, 1, -5), (5, 1, 4), BEAM)
    site.box((-5, 2, -5), (5, 2, 4), WOOD)
    for column in range(-1, 2):
        site.put(column, 1, 6, stair("spruce", "north"))
        site.put(column, 1, 5, BEAM)
        site.put(column, 2, 5, stair("spruce", "north"))
    for side in (-1, 1):
        edge = 5 * side
        beam(site, (edge, 2, -6), (edge, 2, 5))
        for row in (-5, -1, 4):
            site.pillar(edge, row, 1, 4, POST)
            site.put(edge, 5, row, "lantern")
        for row in (-4, -3, -2, 0, 1, 2, 3):
            site.put(edge, 3, row, RAIL)
        site.pillar(2 * side, 5, 1, 2, POST)
        site.put(2 * side, 3, 5, "lantern")
        for column in (2, 3, 4):
            site.put(column * side, 3, 4, RAIL)
        site.put(4 * side, 3, -4, "loom[facing=south]")
        site.put(4 * side, 3, -3, "white_wool")
    cabinet(site, DOCK, WOOD, "orange_wool", BEAM + "[axis=x]", WOOD)
    cargo(site)
    rigging(site)
    balloon(site)
    if inhabited:
        ray = Occupant(NAMESPACE + ":beacon_ray", (0.5, 5.6, 0.5))
        site.occupants.append(ray)
    railings(site)
    return site


def cargo(site):
    """左右两路引航灯各有开关，卷线架和收起的帆布摆在甲板外侧"""
    for side in (-1, 1):
        column = side * 3
        for row in (-1, 0, 1):
            site.put(column, 2, row, COPPER)
        site.put(column, 3, 1, LEVER)
        site.put(column, 3, 0, DUST)
        site.put(column, 3, -1, LAMP)
        # 横木穿过帆布卷，铜板固定两头，中间的通道留给登艇的人
        edge = 6 * side
        for row in (-3, 0):
            site.pillar(edge, row, 1, 2, POST)
            site.put(edge, 3, row, "waxed_chiseled_copper")
        for row in (-2, -1):
            site.put(edge, 1, row, BEAM)
            site.put(edge, 2, row, "orange_wool")
            site.put(edge, 3, row, "white_wool")
        beam(site, (edge, 4, -3), (edge, 4, 0))
        site.put(3 * side, 1, 6, "waxed_weathered_cut_copper_slab")
        site.put(4 * side, 1, 5, "waxed_weathered_cut_copper_slab")
        for row in range(6, 9):
            site.put(2 * side, 0, row, "waxed_copper_grate")
            site.put(side, 0, row, "dark_oak_planks")
    for row in range(6, 10):
        site.put(0, 0, row, "spruce_planks")
    for row in range(-3, 5):
        site.put(0, 2, row, "stripped_spruce_log[axis=z]")


def rigging(site):
    """四条系索沿甲板四角升起，铜框把气囊口与缆桩连在一起"""
    for corner in MOORINGS:
        beam(site, (corner, 9, -3), (corner, 9, 3))
        beam(site, (-3, 9, corner), (3, 9, corner))
        for row in MOORINGS:
            site.pillar(corner, row, 2, 4, POST)
            site.pillar(corner, row, 5, 8, CHAIN)
            site.put(corner, 9, row, COPPER)
        site.put(0, 8, corner, HANGING)
    site.box((-2, 9, -2), (2, 9, 2), GREEN)
    site.box((-1, 9, -1), (1, 9, 1), LIGHT)
    for side in (-1, 1):
        for offset in range(-2, 3):
            material = "red_wool"
            if offset % 2 == 0:
                material = "white_wool"
            site.put(side * 3, 8, offset, material)
        site.put(side * 3, 7, 0, "orange_wool")
        site.put(side * 3, 6, 0, HANGING)


def balloon(site):
    """按圆周角裁出十六片布，收口时把半径缩小后露出的缝补齐"""
    for layer, radius in enumerate(BALLOON):
        height = 10 + layer
        inside = radius - 1
        if layer > 0:
            inside = min(inside, BALLOON[layer - 1] - 1)
        if layer + 1 < len(BALLOON):
            inside = min(inside, BALLOON[layer + 1] - 1)
        for column in range(-radius, radius + 1):
            for row in range(-radius, radius + 1):
                distance = math.hypot(column, row)
                if distance > radius + 0.4 or distance < inside:
                    continue
                angle = math.atan2(row, column)
                panel = round(16 * angle / math.tau)
                material = PANELS[panel % len(PANELS)]
                if layer in (0, 1, 14, 15):
                    material = COPPER
                site.put(column, height, row, material)


def prism_arch():
    """南北两道铜拱之间吊起一枚发光的晶体，石路从晶尖下方穿过"""
    site = island("prism_arch", 9, 10, 13)
    for row in range(-8, 9):
        for side in (-1, 1):
            site.put(2 * side, 0, row, TRIM)
            site.put(3 * side, 0, row, TEAL)
            if row % 4 == 0:
                site.put(3 * side, 0, row, LIGHT)
        site.box((-1, 0, row), (1, 0, row), RIM)
    for row in (-3, 3):
        arch(site, 0, row, 6, 8, GREEN)
        for side in (-1, 1):
            column = 6 * side
            site.box((column - 1, 1, row - 1), (column + 1, 2, row + 1), TEAL)
            site.pillar(column, row, 3, 8, RIM)
            for band in (3, 8):
                site.put(column, band, row, COPPER)
            site.pillar(column, row + row // 3, 4, 7, "cyan_stained_glass")
            site.put(column, 3, row + row // 3, LIGHT)
        site.put(0, 14, row, LIGHT)
        site.put(0, 15, row, COPPER)
    site.box((0, 15, -2), (0, 15, 2), TEAL)
    site.put(0, 14, 0, CHAIN)
    crystal(site, 0, 9, 0, 2, 4)
    for column in (-6, 6):
        site.box((column, 8, -2), (column, 8, 2), GREEN)
        site.pillar(column, 0, 6, 7, CHAIN)
        crystal(site, column, 4, 0, 1, 1)
    inlay(site)
    pocket(site, PRISM, TRIM)
    return site


def inlay(site):
    """两道铜拱的倒影嵌在路面上，脚下的铜线从四个拱脚连向中间的光井"""
    for x in range(-5, 6):
        for z in range(-5, 6):
            ring = abs(x) + abs(z)
            if ring == 5 or ring == 2:
                site.put(x, 0, z, COPPER)
            elif ring < 5:
                site.put(x, 0, z, TEAL)
    site.put(0, -1, 0, LIGHT)
    site.put(0, 0, 0, "light_blue_stained_glass")
    for sign in (-1, 1):
        site.put(0, 0, 3 * sign, LIGHT)
        site.put(3 * sign, 0, 0, LIGHT)
        for row in (-3, 3):
            for offset in (3, 4, 5):
                site.put(sign * offset, 0, row, COPPER)
            edge = 6 * sign
            direction = 1
            if row < 0:
                direction = -1
            front = row + direction * 2
            site.put(edge, 1, front, GREEN)
            site.put(edge, 2, front, "waxed_cut_copper_slab")
            for shift in (-1, 1):
                site.put(edge + shift, 3, row, "waxed_oxidized_cut_copper_slab")
                site.put(edge + shift, 8, row, COPPER)
                site.put(edge + shift, 9, row, "waxed_cut_copper_slab")
        for row in (-6, 6):
            site.put(3 * sign, 1, row, "chiseled_polished_blackstone")
            site.put(3 * sign, 2, row, "waxed_oxidized_copper_lantern")
