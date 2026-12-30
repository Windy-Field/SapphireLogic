"""潮汐数码屏的铜框、灯槽和支架，读数由背面的门电路提供"""
from buildings.timber import EDGE, ROOF
from computer.screen import BASE, FACE, SPARE, CROWN

MASK = "black_concrete"
RIM = "polished_blackstone"
BRASS = "waxed_cut_copper"
TRIM = "waxed_exposed_cut_copper"
RIB = "dark_prismarine"
STEP = "waxed_oxidized_cut_copper_slab"


def bezel(site):
    """双窗分别显示十位和个位，两列取指灯对称排列，停机星在正中"""
    for x in range(-13, 14):
        for y in range(5, 18):
            cover(site, x, y)
    for side in (-1, 1):
        brace(site, side)
        for y in (6, 16):
            site.put(7 * side, y, FACE, TRIM)
        for y in (7, 10, 13, 16):
            site.put(12 * side, y, FACE, TRIM)
    for x in SPARE:
        site.put(x, BASE + 4, FACE, "sapphirelogic:sapphire_lamp[lit=false]")
    for x in range(-13, 14):
        site.put(x, 5, FACE + 1, RIB)
        site.put(x, 17, FACE + 1, EDGE)
        site.put(x, 18, FACE, STEP)
    canopy(site)
    for x in (-7, 0, 7):
        site.pillar(x, FACE + 1, 6, 16, RIB)
        site.put(x, 5, FACE + 1, BRASS)
        site.put(x, 17, FACE + 1, BRASS)


def canopy(site):
    """两端的小挑檐和正中的铜脊把两块数码窗连成一座站钟"""
    for side in (-1, 1):
        for x in range(8, 14):
            site.put(x * side, 18, FACE, ROOF)
            site.put(x * side, 18, FACE + 1, STEP)
        for x in (9, 10, 11):
            site.put(x * side, 19, FACE, STEP)
        site.put(10 * side, 18, FACE + 1, TRIM)
    # 屋脊的菱形与后方算盘上的徽记呼应，五个灯位只留开口
    for x in range(-3, 4):
        for y in range(18, CROWN + 4):
            radius = abs(x) + abs(y - CROWN)
            if radius == 3:
                site.put(x, y, FACE, RIB)
            if radius == 2:
                site.put(x, y, FACE, BRASS)
    for x in (-3, -2, 2, 3):
        site.put(x, 18, FACE, ROOF)
        site.put(x, 18, FACE + 1, STEP)


def cover(site, x, y):
    """给每个像素留一格透光孔，凹进去的灯不再盖第二层饰面"""
    point = (x, y, FACE)
    if point in site.blocks:
        if not site.blocks[point].startswith("sapphirelogic:sapphire_lamp"):
            raise ValueError("屏幕遮住了线路 " + str(point))
        return
    behind = site.blocks.get((x, y, FACE - 1), "")
    if behind.startswith("sapphirelogic:sapphire_lamp"):
        return
    block = MASK
    if y in (5, 17) or abs(x) == 13:
        block = BRASS
    elif x == 0 or abs(x) == 7:
        block = RIB
    elif abs(x) >= 8 or y in (6, 16):
        block = RIM
    site.put(x, y, FACE, block)


def brace(site, side):
    """斜撑跨过底层排线，柱脚与电路板相连"""
    x = 12 * side
    z = FACE + 2
    for height in range(5):
        if (x, height, z) in site.blocks:
            raise ValueError("屏幕支座压住了粉线 " + str((x, height, z)))
    site.pillar(x, z, 0, 5, "polished_tuff")
    site.put(x, 1, z, TRIM)
    site.put(x, 4, z, BRASS)
    site.pillar(13 * side, FACE + 1, 5, 17, ROOF)
    site.put(x, 5, FACE + 1, EDGE)
    for y in (5, 11, 17):
        site.put(13 * side, y, FACE + 1, BRASS)
    for y in (6, 16):
        site.put(13 * side, y, FACE + 1, "ochre_froglight")
