"""演算庭的石拱、铜梁和检修窗，外圈与粉线至少留出一格净空"""

RADIUS = 48
EAST = 80
SOUTH = 64
LOWEST = -31
SPACING = 16
RIB = "deepslate_bricks"
CAP = "polished_tuff"
LIGHT = "pearlescent_froglight"
EDGE = "waxed_oxidized_cut_copper"
BAND = "waxed_exposed_cut_copper"
DARK = "dark_prismarine"
TRIM = "waxed_weathered_cut_copper"
BRICK = "tuff_bricks"
WOOD = "dark_oak_planks"
GLASS = "light_blue_stained_glass"
# 从拱顶中心向两侧读，最后两格延伸到柱头
ARCH = (0, 0, 0, 1, 1, 2, 4, 6, 7)


def edge_distance(x, z):
    """切掉上层四个尖角，内侧留出完整的水平机架"""
    return min(RADIUS - abs(x), RADIUS - abs(z), 91 - abs(x) - abs(z))


def underside(site):
    """两边的检修窗对着机架。保留中央双塔、算盘和四位程序区"""
    for x in range(-EAST, EAST + 1):
        for z in range(-SOUTH, SOUTH + 1):
            if edge_distance(x, z) < 0:
                site.put(x, -2, z, deck(x, z))
    for side in (-1, 1):
        portico(site, side, "x")
        portico(site, side, "z")
        for center in range(-40, 41, 16):
            window(site, side, center)
        for z in (-56, 56):
            rose(site, side * 32, z)


def deck(x, z):
    """铜边和嵌灯沿平台外缘收口，纵横通道使用同一组间距"""
    ring = min(EAST - abs(x), SOUTH - abs(z))
    if ring == 2 and (abs(x) + abs(z)) % 8 == 0:
        return "sea_lantern"
    if ring in (1, 14):
        return BAND
    if ring in (0, 3, 12) or x % SPACING == 0 or z % SPACING == 0:
        return EDGE
    return DARK


def window(site, side, center):
    """每个分区上方留两扇能走上去的玻璃窗，中间留十字形铜梁"""
    for start in (56, 71):
        for east in range(-5, 6):
            for offset in range(-6, 7):
                x = side * (start + east)
                z = center + offset
                border = abs(east) == 5 or abs(offset) == 6
                block = GLASS
                if border:
                    block = TRIM
                    if abs(offset) == 6 and abs(east) == 5:
                        block = BAND
                elif east == 0 or offset == 0:
                    block = DARK
                site.put(x, -2, z, block)
        for delta in (-6, 6):
            site.put(side * start, -2, center + delta, LIGHT)


def rose(site, x, z):
    """两端步道各嵌一对菱形蓝晶花窗"""
    for east in range(-5, 6):
        for south in range(-5, 6):
            ring = abs(east) + abs(south)
            if ring > 5:
                continue
            material = EDGE
            if ring == 5:
                material = BAND
            elif ring in (2, 3):
                material = GLASS
            elif ring == 0:
                material = LIGHT
            site.put(x + east, -2, z + south, material)


def portico(site, side, axis):
    """一排石拱沿同一根铜梁排列，前后两道拱券错开一层，露出里侧的深色石材"""
    span = EAST
    if axis == "z":
        span = SOUTH
    for distance in range(-span, span + 1):
        gap = abs(distance) % SPACING
        gap = min(gap, SPACING - gap)
        x = distance
        z = SOUTH * side
        inner_x = x
        inner_z = z - side
        if axis == "z":
            x = EAST * side
            z = distance
            inner_x = x - side
            inner_z = z
        arch(site, x, z, gap)
        lining(site, inner_x, inner_z, gap)
        if gap == 8:
            pendant(site, x, z)


def arch(site, x, z, gap):
    """柱身采用深板岩，两侧的凝灰岩拱肩逐格抬高到铜顶"""
    if gap == 0:
        site.pillar(x, z, LOWEST, -2, RIB)
        site.put(x, -1, z, CAP)
        site.put(x, 0, z, "lantern")
    else:
        site.put(x, -1, z, "polished_tuff_slab")
    if gap == 1:
        site.pillar(x, z, LOWEST + 1, -3, BRICK)
    for height in (-5, -19, -29):
        site.put(x, height, z, EDGE)
        site.put(x, height + 1, z, BAND)
        if gap < 2:
            site.put(x, height, z, "waxed_chiseled_copper")
            site.put(x, height - 1, z, RIB)
    # 两层拱使用相同的轮廓，下面一层缩短拱肩
    for top in (-7, -21):
        drop = ARCH[8 - gap]
        if top == -21:
            drop = drop // 2
        stone = top - drop
        site.pillar(x, z, stone, top + 1, CAP)
        site.put(x, stone, z, BRICK)
        if gap == 8:
            site.put(x, stone, z, "waxed_chiseled_copper")
        elif gap <= 1:
            site.put(x, stone - 1, z, BAND)
    if gap == 0:
        for y in (-15, -26):
            site.put(x, y, z, LIGHT)
    site.put(x, LOWEST + 1, z, DARK)
    if gap <= 2:
        site.put(x, LOWEST, z, EDGE)


def lining(site, x, z, gap):
    """木梁和石衬在外框以内，隔着开敞的拱洞仍然看得到接线"""
    if gap <= 2:
        site.pillar(x, z, LOWEST + 1, -3, RIB)
    for top in (-7, -21):
        drop = ARCH[8 - gap]
        if top == -21:
            drop = drop // 2
        site.pillar(x, z, top - drop - 1, top + 4, WOOD)
        site.put(x, top - drop - 1, z, TRIM)
    site.put(x, LOWEST + 1, z, RIB)
    site.put(x, LOWEST + 2, z, BRICK)


def pendant(site, x, z):
    """拱顶正中垂下短链和蓝玻璃航标，留出下半扇窗口"""
    site.put(x, -8, z, "waxed_copper_chain")
    site.put(x, -9, z, "waxed_copper_chain")
    site.put(x, -10, z, BAND)
    site.put(x, -11, z, LIGHT)
    site.put(x, -12, z, GLASS)
    site.put(x, -13, z, "blue_stained_glass")
