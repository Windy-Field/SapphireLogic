"""水边的机械试作场。只作为可放置图纸和试玩世界使用，正常探索不会多出一座工厂"""
from buildings.approach import railings
from buildings.storage import cabinet
from buildings.timber import BASE, BEAM, CHAIN, EDGE, HANGING, POST, RAIL, ROOF, WOOD
from buildings.timber import beam, spire_roof, stair
from pipeline.manifest import NAMESPACE
from pipeline.structure import Structure
from treasure.expedition import WATERWORKS

LOWER = 1
UPPER = 13
PILING = -9
TOWER = 8
WHEEL = -4
BRASS = "waxed_cut_copper"
SHAFT = NAMESPACE + ":drive_shaft[facing=east,stage=1]"


def deck(site):
    """两排落水桩托住木板，水道末端留口向湖里排水"""
    site.box((-11, 0, -9), (11, 0, 9), WOOD)
    for x in (-11, -6, -2, 5, 11):
        beam(site, (x, 0, -9), (x, 0, 9))
        for z in (-9, 0, 9):
            site.pillar(x, z, PILING, -2, BASE)
            if z == 0 and x in (-6, -2, 5):
                continue
            site.pillar(x, z, -1, 1, POST)
            site.put(x, 2, z, BRASS)
            site.put(x, 3, z, "lantern")
    for z in (-9, 9):
        beam(site, (-11, 0, z), (11, 0, z))
        site.box((-10, 1, z), (10, 1, z), RAIL)
    for x in (-11, 11):
        site.box((x, 1, -8), (x, 1, 8), RAIL)
    for x in (-9, 9):
        site.box((x, 0, -8), (x, 0, 8), "stripped_oak_log[axis=z]")
    site.box((-10, 0, 4), (10, 0, 4), "stripped_oak_log[axis=x]")


def channel(site):
    """闸前只留一排水源，落闸后下游会排空，水轮也会跟着停下"""
    site.box((-5, 0, -6), (-3, 0, 5), "tuff_bricks")
    site.box((-5, 0, 6), (-3, 1, 9), "air")
    for x in (-6, -2):
        site.box((x, 1, -6), (x, 1, 8), BASE)
        site.pillar(x, -3, 1, 4, POST)
        site.put(x, 5, -3, "lantern")
    site.box((-5, 1, -6), (-3, 1, -6), BASE)
    site.box((-5, 1, -5), (-3, 1, -5), "water")
    beam(site, (-6, 3, -3), (-2, 3, -3))
    site.put(WHEEL, 3, -3, NAMESPACE + ":sluice_gate[facing=south,stage=1]")
    site.put(WHEEL, 4, -3, "sapphirelogic:sapphire_lever[face=floor,facing=east,powered=false]")
    site.put(WHEEL, 2, 0, NAMESPACE + ":water_wheel[facing=east,stage=1]")
    # 桥下保持一格水道，栏杆与轮缘间隔两格
    site.box((-6, 2, 3), (-2, 2, 5), WOOD)
    for z in range(3, 6):
        site.put(-7, 1, z, stair("spruce", "east"))
        site.put(-1, 1, z, stair("spruce", "west"))
        site.put(-6, 2, z, stair("spruce", "east"))
        site.put(-2, 2, z, stair("spruce", "west"))
    site.box((-5, 3, 5), (-3, 3, 5), RAIL)


def workshop(site):
    """水轮只带动石磨，右边的烟熏炉和晶体谐振器可以独立工作"""
    site.box((-1, 1, 0), (4, 1, 0), "dark_oak_planks")
    for offset in (-3, -2, -1):
        site.put(offset, 2, 0, SHAFT)
    site.put(0, 2, 0, NAMESPACE + ":stone_mill[facing=south,stage=1]")
    site.put(1, 2, 0, "smoker[facing=south]")
    site.put(2, 2, 0, "sapphirelogic:amethyst_oscillator[facing=east,rate=4,running=false,powered=false]")
    site.put(3, 2, 0, "sapphirelogic:sapphire_dust")
    site.put(4, 2, 0, NAMESPACE + ":resonance_kiln[facing=south,stage=1]")
    # 正面五台机器留给操作，工具箱收进后排三格宽的工具架
    for x in (-1, 3):
        site.pillar(x, -4, 1, 4, BEAM)
        site.put(x, 3, -3, HANGING)
        beam(site, (x, 4, -4), (x, 4, -3))
    site.box((0, 1, -4), (2, 1, -4), "bricks")
    cabinet(site, WATERWORKS, "barrel[facing=south]", POST, BEAM + "[axis=x]", WOOD)
    site.put(-1, 1, -3, "crafting_table")
    site.put(3, 1, -3, "stonecutter[facing=south]")
    for x in range(-2, 5):
        site.put(x, 5, -3, stair(EDGE, "north"))
        site.put(x, 5, -4, EDGE)
        site.put(x, 5, -5, stair(EDGE, "south"))
        site.put(x, 6, -4, ROOF)


def electric_drive(site):
    """西侧从小水轮取电，东侧用电池启动独立磨坊，中间只有步道没有暗线"""
    site.box((-9, 1, 0), (-7, 1, 1), "dark_oak_planks")
    for x in (-7, -6, -5):
        site.put(x, 2, 0, SHAFT)
    site.put(-8, 2, 0, NAMESPACE + ":sapphire_dynamo[facing=south,stage=1]")
    site.put(-8, 2, 1, "sapphirelogic:sapphire_dust")
    site.put(-9, 2, 1, "sapphirelogic:sapphire_lamp")

    site.box((6, 1, 5), (9, 1, 5), "dark_oak_planks")
    site.put(6, 2, 5, NAMESPACE + ":sapphire_motor[facing=south,stage=1]")
    site.put(6, 3, 5, "sapphirelogic:sapphire_lever[face=floor,facing=east,powered=false]")
    for x in (7, 8):
        site.put(x, 2, 5, SHAFT)
    site.put(9, 2, 5, NAMESPACE + ":stone_mill[facing=south,stage=1]")


def landing(site, y, column=TOWER, row=-2, front="south"):
    """机头朝井道，背后四排按同一张五乘五图纸摆放，工坊默认朝南"""
    low = row - 4
    high = row
    if front == "north":
        low = row
        high = row + 4
    elif front != "south":
        raise ValueError("升降台的机头应朝南或朝北")
    site.box((column - 2, y, low), (column + 2, y, high), "smooth_stone")
    site.box((column - 1, y, low + 1), (column + 1, y, high - 1), "light_blue_stained_glass")
    for x in (column - 2, column + 2):
        for z in (low, high):
            site.put(x, y, z, BRASS)
    site.put(column, y - 1, low + 2, "amethyst_block")
    site.put(column, y, row, NAMESPACE + ":resonance_lift[facing=" + front + ",stage=1]")


def tower(site):
    """外置吊篮朝湖面，顶层有带栏杆的观景廊，背后竖梯可供检修"""
    for x in (5, 11):
        for z in (-7, -1):
            site.pillar(x, z, 1, UPPER + 4, BEAM)
            for y in (1, 5, 9, 13):
                site.put(x, y, z, BRASS)
        beam(site, (x, UPPER, -7), (x, UPPER, -1))
        site.box((x, UPPER + 1, -7), (x, UPPER + 1, -1), RAIL)
        site.pillar(x, -4, 2, UPPER - 1, CHAIN)
    for y in (5, 9):
        beam(site, (5, y, -7), (11, y, -7))
        site.put(9, y, -6, POST)
        site.put(9, y - 1, -6, HANGING)
        for x in (5, 11):
            site.put(x, y, 0, "stripped_spruce_log[axis=z]")
            site.put(x, y - 1, 0, HANGING)
    site.box((5, UPPER, -7), (11, UPPER, -1), WOOD)
    site.box((7, UPPER, -1), (9, UPPER, -1), "air")
    site.box((5, UPPER + 1, -7), (11, UPPER + 1, -7), RAIL)
    for x in (6, 10):
        site.put(x, UPPER + 1, -1, RAIL)
        site.put(x, UPPER + 4, -1, HANGING)
    site.pillar(8, -7, 1, UPPER, POST)
    site.pillar(8, -8, 1, UPPER, "ladder[facing=north]")
    site.put(8, UPPER + 1, -7, "air")
    for y in (LOWER, UPPER):
        landing(site, y)
    spire_roof(site, TOWER, UPPER + 5, -4, 4)
    site.put(TOWER, UPPER + 10, -4, "lightning_rod[facing=up]")


def build():
    """合并各个可独立搭建的部分，按相邻方块接好栏杆"""
    site = Structure("waterworks")
    deck(site)
    channel(site)
    workshop(site)
    electric_drive(site)
    tower(site)
    railings(site)
    return site


def export(pack):
    """独立的教学模板只在带有机械的版本登记，由玩家或演示存档主动放置"""
    site = build()
    pack.files["data/sapphirelogic/structure/waterworks.nbt"] = site.encode()
