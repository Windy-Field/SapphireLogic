"""磨坊、引水渠和上游瀑布，完整模组和独立预览共用同一座房屋"""
import math
import random

from pipeline.manifest import NAMESPACE
from pipeline.structure import Structure
from buildings.storage import cabinet
from treasure.rewards import MILL
from treasure.expedition import WORKSHOP
from buildings.timber import BASE, BEAM, EDGE, GLASS, HANGING, PLASTER
from buildings.timber import POST, RAIL, ROOF, WOOD, House, beam, canopy, spire_roof

AXLE_X = 6
AXLE_Y = 70
WHEEL_RADIUS = 6
FRONT = -8
STREAM = 0


def mill(site, powered=False):
    """主楼朝南，东侧低屋连接磨房，水轮面朝石桥"""
    pond(site)
    mill_house = House(13, -24, -12, 6, 2)
    mill_house.build(site)
    annex(site, mill_house)
    site.box((19, 68, -16), (19, 70, -15), "air")
    # 在水轮背后补一块石墩，使轮轴穿进底层磨房
    site.box((5, 64, -15), (8, 70, -12), BASE)
    beam(site, (AXLE_X, AXLE_Y, -15), (AXLE_X, AXLE_Y, FRONT), POST)
    clock_house(site)
    workbenches(site)
    if not powered:
        wheel(site)
    guard_walkway(site)
    headwater(site)
    flume(site)
    if powered:
        drive_mill(site)


def annex(site, main):
    """先独立搭出副屋，低屋檐到主楼的东墙为止，保留主楼整层地板和窗框"""
    wing = Structure("mill_annex")
    workroom = House(23, -19, -9, 4, 1)
    workroom.build(wing)
    canopy(wing, workroom.x, workroom.front, 2)
    rear_entries(wing, workroom)
    for point, block in wing.blocks.items():
        x, y, z = point
        if main.left <= x <= main.right and main.back <= z <= main.front:
            continue
        site.put(x, y, z, block)


def rear_entries(site, room):
    """粮架两边各留一道后门，磨坊师从北面回来时不用绕过两栋楼去找床"""
    wall = room.back
    for side in (-1, 1):
        x = room.x + 2 * side
        site.pillar(x, wall, 68, 70, "air")
        site.pillar(x + side, wall, 68, 71, POST)
        beam(site, (x - 1, 71, wall), (x + 1, 71, wall))
        site.put(x, 67, wall - 1, "polished_andesite")
        site.put(x, 71, wall - 1, "spruce_slab[type=top]")
        site.put(x + side, 71, wall - 1, BEAM)
        site.put(x + side, 70, wall - 1, "lantern[hanging=true]")


def drive_mill(site):
    """大水轮向河心移一格，给磨坊门口留出走廊。传动轴从后面穿进磨坊"""
    axis = AXLE_X - 1
    front = FRONT - 1
    for x in range(axis - WHEEL_RADIUS, axis + WHEEL_RADIUS + 1):
        for y in range(AXLE_Y - WHEEL_RADIUS, AXLE_Y + WHEEL_RADIUS + 1):
            horizontal = max(0, abs(x - axis) - 0.5)
            vertical = max(0, abs(y - AXLE_Y) - 0.5)
            if horizontal * horizontal + vertical * vertical >= WHEEL_RADIUS * WHEEL_RADIUS:
                continue
            site.box((x, y, front - 1), (x, y, front + 1), "air")
    for z in (-10, -9, -8):
        site.put(12, 68, z, RAIL)

    milling_bay(site)
    site.put(axis, AXLE_Y, front, NAMESPACE + ":mill_wheel[facing=south,stage=1]")
    for z in range(-14, front):
        site.put(axis, AXLE_Y, z, NAMESPACE + ":drive_shaft[facing=south,stage=1]")
    site.put(axis, AXLE_Y, -15, NAMESPACE + ":stone_mill[facing=east,stage=1]")

    # 让原版水从槽口落在左侧水斗上。封住槽口或拆轴都能真实地停机
    site.put(-1, 78, -11, WOOD)
    site.put(-1, 77, -11, POST)
    for z in (-10, -9):
        site.put(0, 78, z, "water")
        for x in (-1, 1):
            site.put(x, 78, z, WOOD)
            site.put(x, 77, z, POST)
    site.put(0, 77, -10, WOOD)
    site.put(0, 78, -8, WOOD)
    site.pillar(0, front, 64, 77, "water[level=8]")


def milling_bay(site):
    """把磨机嵌进西侧带窗的小间，玩家能从主屋正面靠近投料口"""
    site.box((5, 64, -18), (7, 66, -15), BASE)
    site.box((5, 67, -18), (8, 67, -15), WOOD)
    site.box((5, 68, -18), (7, 71, -14), PLASTER)
    site.box((6, 68, -17), (8, 71, -15), "air")
    site.box((5, 72, -18), (6, 72, -14), ROOF)
    for z in (-18, -14):
        site.pillar(5, z, 68, 71, BEAM)
        site.pillar(7, z, 68, 71, POST)
        site.pillar(6, z, 69, 70, "light_blue_stained_glass")
    site.pillar(5, -17, 69, 70, "light_blue_stained_glass")
    site.pillar(5, -15, 68, 69, POST)
    site.put(6, 68, -17, "barrel[facing=east]")
    site.put(6, 69, -17, "hay_block")
    site.put(7, 71, -16, HANGING)


def pond(site):
    """沿着水轮挖出河湾，让轮缘刚好接触水面"""
    for z in range(-19, 4):
        width = 12 - int(0.055 * (z + 8) ** 2)
        width = max(6, width)
        for x in range(5, width + 3):
            site.pillar(x, z, 63, 67, "air")
            if x < width:
                site.put(x, 62, z, "gravel")
                site.put(x, 63, z, "water")
            else:
                height = 64 + x - width
                site.pillar(x, z, 63, height, BASE)
                site.put(x, height, z, "mossy_stone_bricks")
    # 沿河一面做成石砌挡墙，避免磨房底部悬空
    site.box((7, 63, -19), (14, 66, -12), BASE)
    site.box((7, 63, -12), (12, 66, -11), "mossy_stone_bricks")
    site.box((12, 63, -11), (14, 67, -4), BASE)
    site.box((12, 67, -11), (14, 67, -4), WOOD)
    for z in (-10, -5):
        site.pillar(12, z, 63, 68, POST)
        site.put(12, 69, z, "lantern")


def guard_walkway(site):
    """水车一侧有四格落差，用已有的灯柱和木栏保护工坊门口"""
    for z in (-11, -7, -6, -4):
        site.put(12, 68, z, RAIL)
    # 轮缘下留不出转身空间，沿墙补一段基座，避免水流把生物推入夹缝
    for z in range(-11, -7):
        site.pillar(11, z, 63, 65, BASE)


def wheel(site):
    """纯数据包的木轮用四条正边和四条斜边拼接，八根辐条通到铜包角"""
    corner = 2
    diagonal = WHEEL_RADIUS + corner
    for x in range(-WHEEL_RADIUS, WHEEL_RADIUS + 1):
        for y in range(-WHEEL_RADIUS, WHEEL_RADIUS + 1):
            major = max(abs(x), abs(y))
            minor = min(abs(x), abs(y))
            east = AXLE_X + x
            level = AXLE_Y + y
            if major + minor > diagonal:
                continue
            straight = major == WHEEL_RADIUS
            slope = major + minor == diagonal
            if straight or slope:
                site.put(east, level, FRONT, "dark_oak_wood")
                site.put(east, level, FRONT - 1, EDGE)
                site.put(east, level, FRONT - 2, "dark_oak_wood")
            if minor == round(major * corner / WHEEL_RADIUS):
                site.put(east, level, FRONT, "stripped_oak_wood")
                site.put(east, level, FRONT - 2, "stripped_oak_wood")
            if straight and slope:
                site.put(east, level, FRONT, EDGE)
                site.put(east, level, FRONT + 1, "birch_button[face=wall,facing=south]")
    site.box((5, 69, FRONT), (7, 71, FRONT), "stripped_dark_oak_wood")
    site.put(6, 70, FRONT + 1, ROOF)
    # 轮轴两侧用橡木端面，磨坊门前可看清辐条和水斗的区别
    for side in (-1, 1):
        site.put(6 + side, 70, FRONT, "stripped_oak_log[axis=z]")
        site.put(6, 70 + side, FRONT, "stripped_oak_log[axis=z]")
    site.put(6, 70, FRONT + 2, "stone_button[face=wall,facing=south]")


def clock_house(site):
    """从屋脊侧边升起方形钟楼，东南西北四面都有亮窗"""
    # 钟楼立在主屋檐梁以上，楼下只露出木质顶板
    site.box((16, 77, -22), (18, 77, -18), WOOD)
    site.box((16, 78, -22), (20, 86, -18), PLASTER)
    for x in (16, 20):
        for z in (-22, -18):
            site.pillar(x, z, 78, 86, BEAM)
    for side in (-1, 1):
        for offset in range(-1, 2):
            x = 18 + side * 2
            z = -20 + side * 2
            site.pillar(x, -20 + offset, 84, 85, GLASS)
            site.pillar(18 + offset, z, 84, 85, GLASS)
            site.pillar(x - side, -20 + offset, 84, 85, "ochre_froglight")
            site.pillar(18 + offset, z - side, 84, 85, "ochre_froglight")
    site.box((16, 83, -22), (20, 83, -18), WOOD)
    site.box((16, 86, -22), (20, 86, -18), WOOD)
    spire_roof(site, 18, 87, -20, 3)


def workbenches(site):
    """转轴旁布置磨石和粮袋，另一边提供可用的原版工作区"""
    for x in (9, 10, 15, 16, 17):
        site.put(x, 68, -14, "barrel[facing=up]")
        if x != 15:
            site.put(x, 69, -14, "hay_block")
    site.put(9, 68, -17, "grindstone[face=floor,facing=east]")
    site.put(10, 68, -17, "grindstone[face=floor,facing=east]")
    site.put(17, 68, -18, "composter")
    site.put(20, 68, -11, "crafting_table")
    site.put(21, 68, -11, "furnace[facing=north]")
    # 备料箱嵌在后墙的木桶架里，楼上的交班箱嵌在东墙整排书架中间
    cabinet(site, WORKSHOP, "barrel[facing=south]", "barrel[facing=south]", "spruce_slab")
    cabinet(site, MILL, "bookshelf", "bookshelf", BEAM + "[axis=z]")
    for z in (-20, -16):
        site.pillar(18, z, 73, 74, "bookshelf")
        site.put(18, 75, z, "dark_oak_slab")
    site.put(11, 73, -16, "lectern[facing=west]")
    for x in (11, 15, 18):
        site.pillar(x, -12, 73, 76, BEAM)
    for x in (13, 16):
        site.pillar(x, -12, 74, 75, GLASS)
        site.pillar(x, -13, 74, 75, "ochre_froglight")
        site.put(x, 73, -11, "spruce_slab[type=top]")
        site.put(x, 74, -11, "potted_allium")
        site.put(x, 76, -11, "spruce_trapdoor[half=top]")
    site.put(16, 68, -10, "hay_block")
    site.put(17, 68, -10, "barrel[facing=up]")
    site.put(17, 69, -10, "lantern")


def headwater(site):
    """在北岸堆出被侵蚀的层岩，三段跌水汇入桥下的小河"""
    generator = random.Random(490)
    rock = ["stone", "andesite", "tuff", "stone", "mossy_cobblestone"]
    for x in range(-11, 10):
        for z in range(-43, -23):
            distance = math.hypot(x + 1, (z + 34) * 0.87)
            high = 83 - int(distance * 1.65) + generator.randint(-1, 1)
            if high < 67:
                continue
            for y in range(59, high):
                site.put(x, y, z, generator.choice(rock))
            site.put(x, high, z, "grass_block")
            if generator.random() < 0.35:
                site.put(x, high + 1, z, generator.choice(["fern", "azure_bluet", "short_grass"]))
    for z in range(-35, -20):
        floor = 78
        if z >= -31:
            floor = 74
        if z >= -27:
            floor = 69
        if z >= -24:
            floor = 65
        for x in range(-5, -2):
            site.pillar(x, z, 60, floor, "andesite")
            site.pillar(x, z, floor + 1, 85, "air")
            if z in (-35, -34):
                site.put(x, floor + 1, z, "water")
        for x in (-6, -2):
            site.pillar(x, z, 63, floor + 2, "mossy_cobblestone")
    # 拦住泉眼背面的水，避免它绕进北坡花地
    for x in range(-6, -1):
        site.pillar(x, -36, 68, 80, "andesite")
        site.put(x, 81, -36, "moss_block")
    site.pillar(STREAM, -29, 68, 77, BASE)


def flume(site):
    """高架水槽把水引向轮缘，出水口在木轮上游一格"""
    for z in range(-29, -10):
        if z in (-26, -20, -14):
            site.pillar(STREAM, z, 58, 76, BASE)
            site.box((-1, 75, z), (1, 76, z), "polished_andesite")
            for side in (-1, 1):
                site.put(side, 79, z, "lantern")
        site.put(STREAM, 77, z, WOOD)
        for side in (-1, 1):
            site.put(side, 77, z, POST)
            site.put(side, 78, z, "spruce_slab[type=top]")
        site.put(STREAM, 78, z, "water")
    site.put(0, 78, -30, WOOD)
    # 从轮子的西侧落水，防止水平水流溢入磨坊
    site.put(-1, 78, -11, "water")
    site.put(-1, 77, -11, "air")
    site.put(0, 78, -10, "spruce_planks")
    site.put(-2, 78, -11, RAIL)
    site.put(-1, 78, -10, RAIL)
