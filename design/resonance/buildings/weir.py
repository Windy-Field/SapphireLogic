"""白莲浅滩上的观潮闸，通航的拱孔上方立着四根读数水尺"""
from buildings.approach import railings
from buildings.timber import BASE, BEAM, CHAIN, HANGING, POST, RAIL
from buildings.timber import beam, spire_roof, stair
from pipeline.structure import Structure
from treasure.survey import WEIR

BED = -18
DECK = 4
TOWER = 15
RULERS = [(-9, 1), (-3, 2), (3, 4), (9, 8)]
LIMESTONE = "polished_diorite"
TRIM = "polished_tuff"
CYAN = "light_blue_stained_glass"


def tide_weir():
    """两座岗亭之间是贯通的桥面，从一侧船埠可以上到桥顶"""
    site = Structure("tide_weir")
    site.box((-18, 0, -3), (18, 16, 3), "air")
    site.box((-18, 3, -2), (18, DECK, 2), BASE)
    site.box((-18, DECK, -1), (18, DECK, 1), "polished_andesite")
    for x in range(-12, 13, 6):
        pier(site, x)
    for x in (-TOWER, TOWER):
        gatehouse(site, x)
    for x, weight in RULERS:
        gauge(site, x, weight)
    railings(site)
    dock(site)
    # 箱子居中靠在西亭的灯窗下，两边的低凳不遮住窗格
    for side in (-1, 1):
        site.put(-TOWER + side, DECK + 1, -1, "spruce_slab[type=top]")
    WEIR.place(site)
    return site


def pier(site, x):
    """桥墩插入湖床，倒楼梯做拱肩，中间三格可划船通过"""
    site.box((x, BED, -2), (x, 2, 2), "tuff_bricks")
    for side, facing in ((-1, "east"), (1, "west")):
        site.box((x + side, 1, -2), (x + side, 2, 2), BASE)
        site.box((x + side, 0, -2), (x + side, 0, 2), stair("stone_brick", facing, True))
        site.box((x + side * 2, 2, -2), (x + side * 2, 2, 2), stair("stone_brick", facing, True))
    for z in (-3, 3):
        site.pillar(x, z, BED, 3, BASE)
        site.put(x, 4, z, TRIM)
        site.put(x, 5, z, "stone_brick_wall")
    site.put(x, 5, 2, "stone_brick_wall")
    site.put(x, 5, -2, "stone_brick_wall")
    site.put(x, 6, 2, "lantern")


def gauge(site, x, weight):
    """每根水尺用对应数量的蓝格表示位权，面向桥面的拉杆可点亮脚灯"""
    for z in (-2, 2):
        site.box((x - 2, DECK + 1, z), (x + 2, DECK + 1, z), RAIL)
    site.pillar(x, -2, 5, 6, TRIM)
    site.pillar(x, -2, 7, 6 + weight, "blue_ice")
    for step in range(1, weight + 1):
        site.put(x, 6 + step, -1, CYAN)
    site.put(x, 7 + weight, -2, LIMESTONE)
    site.put(x, 8 + weight, -2, "smooth_quartz_slab")
    # 开始时点亮一、四、八三盏灯，玩家可以独立拨动四个拉杆
    active = str(weight in (1, 4, 8)).lower()
    site.put(x, 5, -2, "redstone_lamp[lit=" + active + "]")
    site.put(x, 5, -1, "lever[face=wall,facing=south,powered=" + active + "]")


def gatehouse(site, x):
    """拱闸两端各有一扇镶蓝玻璃的灯窗，侧门通向桥面"""
    site.box((x - 3, BED, -3), (x + 3, DECK, 3), BASE)
    for z in (-3, 3):
        for offset in (-3, 3):
            site.pillar(x + offset, z, BED, 3, "tuff_bricks")
            site.put(x + offset, 4, z, TRIM)
        site.box((x - 2, 1, z), (x + 2, 1, z), "mossy_stone_bricks")
    site.box((x - 2, DECK, -2), (x + 2, DECK, 2), "spruce_planks")
    for side in (-2, 2):
        for z in (-2, 2):
            site.pillar(x + side, z, 5, 11, BEAM)
            site.put(x + side, 5, z, TRIM)
            site.put(x + side, 10, z, POST)
        beam(site, (x + side, 11, -3), (x + side, 11, 3))
    for z in (-2, 2):
        beam(site, (x - 3, 11, z), (x + 3, 11, z))
        site.box((x - 1, 5, z), (x + 1, 5, z), POST)
        site.box((x - 1, 10, z), (x + 1, 10, z), POST)
        for height in range(6, 10):
            for offset in range(-1, 2):
                block = "blue_stained_glass"
                if offset == 0:
                    block = CYAN
                if height in (7, 8) and offset == 0:
                    block = "pearlescent_froglight"
                site.put(x + offset, height, z, block)
    site.put(x, 10, 0, CHAIN)
    site.put(x, 9, 0, HANGING)
    site.box((x - 4, 12, -4), (x + 4, 12, 4), BEAM)
    site.pillar(x, 0, 11, 12, POST)
    spire_roof(site, x, 13, 0, 4)


def dock(site):
    """东侧楼梯落到水面上方的木码头，留两格宽的登船通道"""
    for z in (2, 3):
        site.box((14, 5, z), (16, 7, z), "air")
    for step in range(4):
        z = 7 - step
        site.box((14, BED, z), (16, step, z), BASE)
        site.box((14, step + 1, z), (16, step + 1, z), stair("stone_brick", "north"))
    site.box((12, 0, 8), (18, 0, 10), "spruce_planks")
    for x in (12, 18):
        for z in (8, 10):
            site.pillar(x, z, BED, 1, POST)
        site.put(x, 2, 10, "lantern")
