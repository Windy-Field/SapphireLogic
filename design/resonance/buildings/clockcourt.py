"""钟庭的地面表盘、四角存储电路和入口指引"""
import math

from buildings import clockhand, clocktower
from buildings.approach import approach
from buildings.clocktower import towers, galleries, clock
from buildings.masonry import COPPER, DUST, GREEN, LAMP, LEVER, LIGHT, TEAL, TRIM
from buildings.names import STRUCTURE_NAMES
from pipeline.inhabitants import Occupant
from pipeline.inscriptions import lettering
from pipeline.manifest import NAMESPACE
from pipeline.structure import Structure
from pipeline.world_text import SIGNS

GROUND = -1
FLOOR = 1
RADIUS = 24
STATION = 9
MARK_RADIUS = 6
SIGN_ROW = 18
PULSE = "sapphirelogic:sapphire_button[face=floor,facing=north,powered=false]"
RESET = "sapphirelogic:sapphire_lever[face=floor,facing=north,powered=true]"
COVERED = DUST + "[covered=true]"
PAVING = "polished_tuff"
EDGE = "deepslate_tiles"
BAND = "waxed_weathered_cut_copper"
CAP = "waxed_chiseled_copper"
PILLAR = "chiseled_tuff_bricks"
BIOMES = ["sapphirelogic:chime_ridges", "sapphirelogic:verdigris_flats", "sapphirelogic:copper_braids"]
# 当人面向南时，左手朝东。其余三座照着第一座旋转，不做镜像，以免翻转时钟口
FACINGS = ("south", "west", "north", "east")


def court():
    """在同一座方形基座上搭钟楼和半开放的侧廊，中间给锤臂和地波留足空间"""
    site = Structure("clock_court")
    site.box((-26, 2, -26), (26, 20, 24), "air")
    terrace(site)
    clock(site, GROUND)
    towers(site, GROUND)
    galleries(site, GROUND)
    for turn, facing in enumerate(FACINGS):
        station(site, turn, facing)
        beat_lights(site, turn)
    inscriptions(site)
    site.occupants.append(Occupant(NAMESPACE + ":pendulum_colossus", (0.5, FLOOR + 1, 0.5)))
    clockhand.assemble(site, clocktower.CLOCK_HEIGHT, clocktower.CLOCK_ROW)
    return site


def terrace(site):
    """铜环和十二道刻线围住巨像。两条斜向嵌线标出会放电的位置"""
    for x in range(-RADIUS, RADIUS + 1):
        for z in range(-RADIUS, RADIUS + 1):
            radius = math.hypot(x, z)
            if radius > RADIUS + 0.32:
                continue
            site.pillar(x, z, GROUND, FLOOR - 1, "tuff_bricks")
            site.put(x, FLOOR, z, paving(x, z, radius))
    for number in range(12):
        angle = number * math.tau / 12
        for radius in range(13, 17):
            x = round(radius * math.cos(angle))
            z = round(radius * math.sin(angle))
            site.put(x, FLOOR, z, TRIM)
        site.put(x, FLOOR, z, LIGHT)
    for turn in range(4):
        for step in range(3, 14):
            x, z = rotate(step, step, turn)
            site.put(x, FLOOR, z, CAP)
            x, z = rotate(step, step - 1, turn)
            site.put(x, FLOOR, z, COPPER)
        for offset in (-1, 1):
            x, z = rotate(offset, 4, turn)
            site.put(x, FLOOR, z, GREEN)
        for step in range(8, 13):
            x, z = rotate(0, step, turn)
            site.put(x, FLOOR, z, TRIM)
        x, z = rotate(0, 4, turn)
        site.put(x, FLOOR, z, LIGHT)
    approach(site, RADIUS, FLOOR, 4, 1, GROUND)


def paving(x, z, radius):
    """外圈由深浅两色石砖收边，四条主路从白色石英刻线穿过铜环"""
    if radius < 3 or radius > RADIUS - 1:
        return EDGE
    if abs(radius - 3.7) < 0.54 or abs(radius - 14.5) < 0.49:
        return COPPER
    if abs(radius - 5) < 0.54 or abs(radius - 15.5) < 0.52:
        return TEAL
    if abs(radius - 13.5) < 0.51 or abs(radius - 18.5) < 0.5:
        return BAND
    if x == 0 or z == 0:
        return "smooth_stone"
    if min(abs(x), abs(z)) == 2:
        return "tuff_bricks"
    if radius < 6:
        return "polished_deepslate"
    if abs(radius - 21.5) < 0.52:
        return TEAL
    if radius > 16:
        return "stone_bricks"
    return PAVING


def rotate(x, z, turn):
    """围绕正中间的方块顺时针旋转四分之一圈"""
    for step in range(turn):
        x, z = -z, x
    return x, z


def socket(turn, right, forward):
    """以存储单元为原点，向右为复位，向前为输出。初始朝向是南"""
    return rotate(-STATION - right, STATION + forward, turn)


def put_part(site, turn, right, forward, block, base):
    """把接头放在同一高度，脚下的不同材料区分按钮、存储和复位"""
    x, z = socket(turn, right, forward)
    site.put(x, FLOOR, z, base)
    site.put(x, FLOOR + 1, z, block)


def station(site, turn, facing):
    """每个存储单元的 D 来自非门，复位信号也送往非门，只有解除复位后才能写入一"""
    for right in range(-3, 4):
        x, z = socket(turn, right, 0)
        site.put(x, FLOOR, z, TRIM)
    memory = "sapphirelogic:memory_cell[facing=" + facing + ",powered=false]"
    inverter = "sapphirelogic:not_gate[facing=" + facing + ",powered=false]"
    put_part(site, turn, 0, 0, memory, CAP)
    put_part(site, turn, -3, 0, PULSE, "gold_block")
    put_part(site, turn, 3, 0, RESET, "waxed_exposed_chiseled_copper")
    put_part(site, turn, 0, 1, LAMP, CAP)
    put_part(site, turn, -1, -2, LAMP, TRIM)
    put_part(site, turn, 0, -3, inverter, BAND)
    # 下层布线全部盖好，玩家可以专心看钟摆和灯，不必为走位再穿一套绝缘装备
    for step in (1, 2):
        put_part(site, turn, -step, 0, COVERED, TRIM)
        put_part(site, turn, step, 0, COVERED, TRIM)
        put_part(site, turn, 0, -step, COVERED, TEAL)
    for step in range(4):
        put_part(site, turn, step, -4, COVERED, BAND)
    for step in range(1, 4):
        put_part(site, turn, 3, -step, COVERED, BAND)
    for right in (-4, -2):
        x, z = socket(turn, right, 1)
        site.put(x, FLOOR, z, "waxed_cut_copper")
        site.put(x, FLOOR + 1, z, "waxed_cut_copper_slab")


def beat_lights(site, turn):
    """三盏灯下各装一个真实的蓝晶拉杆，玩家从四面都能数出下一拍"""
    for index in (-1, 0, 1):
        x, z = rotate(-index, MARK_RADIUS, turn)
        site.put(x, FLOOR - 1, z, LEVER)
        site.put(x, FLOOR, z, LAMP)


def inscriptions(site):
    """不挡住正门台阶，进场时能读完敲钟和存招的方法"""
    wake = SIGNS.lines("court.wake", [
        STRUCTURE_NAMES["clock_court"],
        ("手持紫水晶碎片", "Use an amethyst"),
        ("右键钟摆巨像开战", "shard on the"),
        ("和平难度无法唤醒", "colossus to fight")
    ])
    counter = SIGNS.lines("court.lamp", [
        ("三声钟响", "Three chimes"),
        ("在亮灯的一角", "At a lit corner"),
        ("按金座上的按钮", "press the button"),
        ("第四拍回击", "Counter on four")
    ])
    for column, lines in ((-4, wake), (4, counter)):
        site.pillar(column, SIGN_ROW, GROUND, 2, PILLAR)
        site.put(column, 3, SIGN_ROW, "dark_oak_sign[rotation=0]")
        lettering(site, (column, 3, SIGN_ROW), lines, "yellow")
