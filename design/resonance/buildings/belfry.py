"""鸣石林的三钟楼。三只原版铜钟都可以站在台上敲响"""
from buildings.storage import cabinet
from buildings.timber import BASE, BEAM, CHAIN, EDGE, HANGING, POST, RAIL, ROOF
from buildings.timber import WOOD, beam, spire_roof
from buildings.approach import FOOT, approach, railings
from pipeline.structure import Structure
from treasure.survey import BELL

WIDTH = 6
GALLERY = 4
CAPITAL = "chiseled_tuff_bricks"


def bell_tower():
    """从正面台阶登上敞开的钟室，背后保留一条观景通道"""
    site = Structure("bell_tower")
    site.box((-WIDTH, 0, -6), (WIDTH, 14, 10), "air")
    terrace(site)
    stonework(site)
    for x in (-5, 5):
        for z in (-4, 4):
            column(site, x, z)
    belfry(site)
    crown(site)
    cabinet(site, BELL, "polished_tuff", POST, BEAM + "[axis=x]", WOOD)
    return site


def terrace(site):
    """实体基座插入山坡，前方五级台阶和两边的压顶同高"""
    site.box((-6, FOOT, -5), (6, GALLERY - 1, 5), BASE)
    site.box((-6, GALLERY, -5), (6, GALLERY, 5), "polished_andesite")
    site.box((-4, GALLERY, -3), (4, GALLERY, 3), "spruce_planks")
    for x in (-6, 6):
        for z in range(-4, 5, 2):
            site.pillar(x, z, FOOT, GALLERY - 1, "tuff_bricks")
        site.box((x, GALLERY + 1, -3), (x, GALLERY + 1, 3), RAIL)
    site.box((-4, GALLERY + 1, -5), (4, GALLERY + 1, -5), RAIL)
    approach(site, 6, GALLERY, 3, 1)
    railings(site)


def stonework(site):
    """把平直的石座分成三段拱龛，石柱脚和墙顶各压一层铜边"""
    for side in (-1, 1):
        edge = 6 * side
        for row in range(-5, 6):
            site.put(edge, 3, row, EDGE)
            site.put(edge, FOOT, row, "polished_tuff")
        for center in (-3, 0, 3):
            for offset in (-1, 1):
                row = center + offset
                site.pillar(edge, row, FOOT + 1, 2, "tuff_bricks")
                site.put(edge, 2, row, CAPITAL)
                site.put(edge, -3, row, CAPITAL)
            site.pillar(edge, center, -2, 1, "dark_prismarine")
            site.put(edge, 2, center, "waxed_chiseled_copper")
            site.put(edge, 0, center, "sea_lantern")
            site.put(edge + side, 0, center, "waxed_oxidized_copper_grate")
            site.put(edge + side, -1, center, "polished_tuff_slab[type=top]")
        for row in (-5, 5):
            site.pillar(6 * side, row, FOOT, 3, "polished_tuff")
            site.put(6 * side, 3, row, CAPITAL)
            site.pillar(5 * side, row, FOOT, 3, "tuff_bricks")
            for height in (-3, 1, 3):
                site.put(5 * side, height, row, EDGE)
    for column in range(-4, 5):
        site.put(column, 3, -5, EDGE)
        if column % 2 == 0:
            site.pillar(column, -5, FOOT, 2, "polished_tuff")
            site.put(column, 2, -5, CAPITAL)


def column(site, x, z):
    """白色钟柱呼应山脊上的石叉，柱脚和斗拱用深色材料分开"""
    site.pillar(x, z, 5, 6, "polished_diorite")
    site.put(x, 7, z, BEAM)
    site.pillar(x, z, 8, 12, "calcite")
    site.put(x, 13, z, POST)
    site.put(x, 14, z, BEAM)
    site.put(x, 15, z, CAPITAL)
    outward = 1
    if x < 0:
        outward = -1
    site.pillar(x + outward, z, 12, 14, POST)
    site.put(x + outward, 11, z, HANGING)
    site.put(x - outward, 12, z, BEAM)
    site.put(x - outward * 2, 13, z, POST)


def belfry(site):
    """降低侧钟并留出敲击空间，原版钟贴在短梁底部"""
    for z in (-4, 4):
        beam(site, (-6, 14, z), (6, 14, z))
        beam(site, (-5, 11, z), (5, 11, z), POST)
    for x in (-5, 5):
        beam(site, (x, 14, -5), (x, 14, 5))
        beam(site, (x, 11, -4), (x, 11, 4), POST)
    beam(site, (-5, 11, 0), (5, 11, 0))
    for x in (-3, 0, 3):
        base = 7
        if x == 0:
            base = 8
        site.pillar(x, 0, base + 2, 10, CHAIN)
        beam(site, (x - 1, base + 1, 0), (x + 1, base + 1, 0), POST)
        site.put(x, base + 1, 0, "waxed_cut_copper")
        site.put(x, base, 0, "bell[attachment=ceiling,facing=north]")
    for z in (-4, 4):
        site.put(0, 13, z, "blue_stained_glass")
        site.put(0, 12, z, "pearlescent_froglight")


def crown(site):
    """屋脊悬出柱列，四角挑起，中间以青蓝玻璃塔刹收顶"""
    site.box((-7, 15, -7), (7, 15, 7), BEAM)
    site.box((-6, 15, -6), (6, 15, 6), "spruce_planks")
    spire_roof(site, 0, 16, 0, 7)
    for x in (-7, 7):
        for z in (-7, 7):
            site.put(x, 17, z, EDGE)
            site.put(x, 18, z, "waxed_oxidized_cut_copper_slab")
    site.pillar(0, 0, 23, 24, ROOF)
    site.put(0, 25, 0, "waxed_cut_copper")
    site.put(0, 26, 0, "blue_ice")
    site.put(0, 27, 0, "amethyst_cluster")
