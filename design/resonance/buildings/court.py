"""演算庭的观景台、检修廊和算楼，建筑与实体电路分别装配"""
from buildings.abacus import abacus
from buildings.cloudbank import edge_distance, underside, RADIUS
from buildings.timber import BEAM, CHAIN, EDGE, HANGING, POST, RIDGE, ROOF
from buildings.timber import beam, spire_roof, stair
from computer.symmetry import inspect_frame
from pipeline.structure import Structure

STONE = "polished_tuff"
LIGHT = "polished_diorite"
GOLD = "waxed_cut_copper"
AMBER = "ochre_froglight"
BLUE = "light_blue_stained_glass"
WALK = "stone_bricks"
PILLARS = (-28, -16, -4, 8, 20, 32)


def court(site):
    """由现有主板决定留空区域。檐口和廊柱若侵入电路，构建时直接报告位置"""
    frame = Structure("court")
    terrace(frame, site)
    underside(frame)
    abacus(frame)
    for side in (-1, 1):
        colonnade(frame, side)
        tower(frame, side * 36, -40, 34, 5)
        tower(frame, side * 45, 39, 14, 2)
        for z in (-56, 56):
            tower(frame, side * 72, z, 9, 2)
    front_walk(frame)
    inspect_frame(frame)
    for point, block in frame.blocks.items():
        if point in site.blocks:
            raise ValueError("观景回廊侵入线路 " + str(point))
        x, y, z = point
        site.put(x, y, z, block)


def terrace(site, machine):
    """外沿以石砖、锈铜和低矮栏板收边，中央通道向操作台敞开"""
    for x in range(-RADIUS, RADIUS + 1):
        for z in range(-RADIUS, RADIUS + 1):
            inset = edge_distance(x, z)
            if inset < 0:
                continue
            material = WALK
            if inset in (0, 3):
                material = RIDGE
            if inset == 1:
                material = EDGE
            if (x, -1, z) not in machine.blocks:
                site.put(x, -1, z, material)
            if inset == 0:
                site.put(x, 0, z, "polished_tuff_slab")
                if (abs(x) + abs(z)) % 8 == 0:
                    site.put(x, 0, z, STONE)
                    site.put(x, 1, z, "lantern")


def colonnade(site, side):
    """两条检修廊贴着主板的边缘，每一跨都留出入口"""
    center = side * 45
    for z in PILLARS:
        for x in (center - 2, center + 2):
            site.pillar(x, z, 0, 1, STONE)
            site.pillar(x, z, 2, 5, LIGHT)
            site.pillar(x, z, 6, 8, BEAM)
            site.put(x, 6, z, GOLD)
            for direction, facing in ((-1, "south"), (1, "north")):
                site.put(x, 6, z + direction, POST)
                site.put(x, 7, z + direction, BEAM)
                site.put(x, 7, z + direction * 2, stair("spruce", facing, True))
        beam(site, (center - 3, 8, z), (center + 3, 8, z))
        site.pillar(center, z, 6, 7, CHAIN)
        site.put(center, 5, z, AMBER)
        site.put(center, 4, z, HANGING)
    for offset in range(-3, 4):
        x = center + offset
        height = 11 - (abs(offset) + 1) // 2
        material = ROOF
        if abs(offset) % 2 == 1:
            facing = "west"
            if offset < 0:
                facing = "east"
            material = stair(EDGE, facing)
        beam(site, (x, height - 1, -33), (x, height - 1, 36))
        site.box((x, height, -33), (x, height, 36), material)


def front_walk(site):
    """沿云海布置对称的灯柱和休息座，中央十七格留作登陆平台"""
    for x in (-36, -24, -12, 12, 24, 36):
        site.pillar(x, 47, 0, 1, STONE)
        site.pillar(x, 47, 2, 3, POST)
        site.put(x, 4, 47, AMBER)
        site.put(x, 5, 47, "waxed_oxidized_cut_copper_slab")
        for offset in (-3, -2, 2, 3):
            site.put(x + offset, 0, 47, stair("spruce", "south"))


def tower(site, x, z, top, radius):
    """四面环窗沿同一组柱子向上叠层，中间的灯芯照亮蓝玻璃"""
    for east in (-radius, radius):
        for south in (-radius, radius):
            site.pillar(x + east, z + south, -1, top, BEAM)
    for level in range(0, top, 8):
        if level + 5 > top:
            break
        lantern_room(site, x, z, level, radius)
    site.box((x - radius, top - 1, z - radius), (x + radius, top - 1, z + radius), BEAM)
    spire_roof(site, x, top, z, radius + 1)
    if top >= 30:
        site.pillar(x, z, top + radius + 1, top + radius + 3, RIDGE)
        site.put(x, top + radius + 4, z, AMBER)
        site.put(x, top + radius + 5, z, "waxed_lightning_rod[facing=up]")


def lantern_room(site, x, z, base, size):
    """底层保持四面开敞，上层有檐、白石窗框和嵌铜玻璃"""
    if base > 0:
        site.box((x - size, base - 1, z - size), (x + size, base - 1, z + size), BEAM)
    for side in (-1, 1):
        for offset in range(1 - size, size):
            window(site, x + offset, z + side * size, base, offset, size)
            window(site, x + side * size, z + offset, base, offset, size)
            site.put(x + offset, base + 6, z + side * (size + 1), EDGE)
            site.put(x + side * (size + 1), base + 6, z + offset, EDGE)
    site.pillar(x, z, base + 4, base + 6, CHAIN)
    site.put(x, base + 3, z, AMBER)


def window(site, x, z, base, offset, size):
    """首层的门洞至少三格宽，竖窗间的白柱一直落到下层横梁"""
    if base == 0 and abs(offset) <= 1:
        site.put(x, 5, z, POST)
        site.put(x, 6, z, BEAM)
        return
    block = BLUE
    if abs(offset) == size - 1:
        block = LIGHT
    if offset % 3 == 0:
        block = POST
    site.pillar(x, z, base + 1, base + 5, block)
    site.put(x, base, z, STONE)
    site.put(x, base + 6, z, BEAM)
    if abs(offset) == 1 and base > 0:
        site.put(x, base + 3, z, AMBER)
