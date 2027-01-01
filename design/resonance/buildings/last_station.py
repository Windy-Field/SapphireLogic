"""末班站的实物报台、收信室和末班车名册"""
from buildings import station_hall, station_rigging
from buildings.masonry import COPPER, DUST, LAMP, LIGHT, TEAL
from buildings.station_hall import CENTER_ROW, DECK, DESK, FRAME, GROUND, IRON, SIDES, UPPER
from pipeline.inhabitants import Occupant
from pipeline.manifest import NAMESPACE
from pipeline.structure import Structure
from treasure.pools import Chest, item, journal

CODES = {"D": "11110101", "R": "10111101", "U": "10101111"}
BUTTON_ROW = 2
UNIT = 10
RADIO = UPPER + 1
BIOMES = ["sapphirelogic:wind_terraces", "sapphirelogic:shattered_spires", "sapphirelogic:chime_ridges"]
WIRE = DUST + "[covered=true]"
BUTTON = "sapphirelogic:sapphire_button[face=floor,facing=north,powered=false]"


def build(pack):
    """场地和实物线路分开搭建，最后安放报台和唯一的零号救援机"""
    pack.addon.text("listener.sapphirelogic.rescued_tag", "第三十七名 · 已接回", "Passenger 37 · Home")
    site = Structure("last_station")
    station_hall.foundation(site)
    station_rigging.build(site)
    office(site, pack)
    terminal(site, -DESK, 0, "D")
    terminal(site, 0, CENTER_ROW, "R")
    terminal(site, DESK, 0, "U")
    site.occupants.append(Occupant(NAMESPACE + ":listener", (0.5, DECK, 0.5)))
    return site


def office(site, pack):
    """办公厅两侧分别安放读带机和名册，中轴留给玩家通行"""
    site.put(-2, DECK, -19, NAMESPACE + ":tape_reader[facing=north]")
    site.put(-2, DECK, -20, WIRE)
    site.put(-2, DECK, -21, LAMP)
    supplies(site, pack)


def supplies(site, pack):
    """每个站都保留一张未完成的回信和可误操作后重做的普通纸"""
    cabinet = Chest("last_station", "末班车名册", "Last Manifest", "chest", "south", (2, DECK, -19))
    cabinet.track = "10111100"
    cabinet.required.append(item("paper", 4, 4))
    cabinet.required.append(item("amethyst_shard"))
    cabinet.required.append(journal("last_station", ("末班车", "Last Car"), "值班员 / Dispatcher", [
        ("第四十七日，雪停\n\n三十六个人，点了三遍\n\n缆车已经下山，井里却还有三短三长三短的求救声",
         "Day 47. Snow stopped\n\nAll 36 accounted for. The last car left. Three short, three long, three short. Who is still calling?"),
        ("第三十七名\n零号救援机\n尚未接回\n\n回执 R 是短长短\n给 A 带补上第八个孔，在值班室用十刻档播放",
         "Passenger 37\nRescue Unit Zero\nStill waiting\n\nReply R, dot dash dot. Add hole 8 to the A tape. Play at 10 ticks per beat")
    ]))
    cabinet.vanilla_table = "minecraft:chests/abandoned_mineshaft"
    cabinet.tags.append("ingots/copper")
    cabinet.write(pack)
    cabinet.place(site)


def terminal(site, east, row, name):
    """先截出一个十刻短点，再沿延时器链依次取出六个亮拍"""
    site.box((east - 6, UPPER, row - 2), (east + 6, UPPER, row + 3), TEAL)
    site.put(east, UPPER, row + BUTTON_ROW, "gold_block")
    site.put(east, RADIO, row + BUTTON_ROW, BUTTON)
    side = 1
    if east < 0:
        side = -1
    if east == 0:
        center_line(site, row)
    else:
        pulse(site, east, row, side)
        taps(site, east, row, side, CODES[name])
    samples(site, east, row, name)
    site.put(east, RADIO, row - 3, LAMP)


def center_line(site, row):
    """中站的左右半边各发三拍。右边两路都额外延后四十刻，拼成对称的短长短"""
    for side in SIDES:
        pulse(site, 0, row, side)
        outward = "west"
        inward = "east"
        delays = (1, 1, 1)
        pauses = (20, 10)
        if side > 0:
            outward = "east"
            inward = "west"
            delays = (14, 14, 15)
            pauses = (10, 20)
        for offset, ticks in enumerate(delays):
            column = side * (offset + 2)
            for branch in (2, 4):
                site.put(column, RADIO, row + branch, delay(outward, ticks))
        for offset, ticks in enumerate(pauses):
            site.put(side * (4 - offset * 2), RADIO, row, delay(inward, ticks))
        for column in (1, 3, 5):
            site.put(side * column, RADIO, row, WIRE)
            site.put(side * column, RADIO, row - 1, delay("north", 1))
    site.box((-5, RADIO, row - 2), (5, RADIO, row - 2), WIRE)


def pulse(site, east, row, side):
    """按钮给出二十刻信号，直通线与延后十刻的支路在与门重叠十刻"""
    for offset in range(1, 5):
        site.put(east + side * offset, RADIO, row + 2, WIRE)
    site.put(east, RADIO, row + 3, delay("south", UNIT))
    for offset in range(7):
        site.put(east + side * offset, RADIO, row + 4, WIRE)
    for along in (2, 3):
        site.put(east + 6 * side, RADIO, row + along, WIRE)
    site.put(east + 5 * side, RADIO, row + 2, "sapphirelogic:and_gate[facing=north,powered=false]")
    site.put(east + 5 * side, RADIO, row + 1, delay("north", 1))


def taps(site, east, row, side, pattern):
    """相邻亮拍延后十刻，隔一个暗拍就延后二十刻，六路输出经过单向隔离再合流"""
    direction = "west"
    if side < 0:
        direction = "east"
    previous = 0
    count = 0
    for beat, value in enumerate(pattern):
        if value == "0":
            continue
        column = east + side * (5 - 2 * count)
        if count > 0:
            distance = (beat - previous) * UNIT
            site.put(column + side, RADIO, row, delay(direction, distance))
        site.put(column, RADIO, row, WIRE)
        site.put(column, RADIO, row - 1, delay("north", 1))
        previous = beat
        count = count + 1
    if count != 6:
        raise ValueError("报台需要六个亮拍 " + pattern)
    site.box((east - 5, RADIO, row - 2), (east + 5, RADIO, row - 2), WIRE)


def delay(facing, ticks):
    """逐个检查档位，避免图纸上的延时超过游戏允许的二十刻"""
    if ticks < 1 or ticks > 20:
        raise ValueError("发报延时越界 " + str(ticks))
    return "sapphirelogic:sapphire_delay[facing=" + facing + ",delay=" + str(ticks) + ",powered=false]"


def samples(site, east, row, name):
    """从左向右对照八盏眼灯，中站以铜梁隔开前四位和后四位"""
    left = east - 4
    end = left + 7
    if east < 0:
        left = east - 3
        end = left + 7
    if east == 0:
        end = 4
    pattern = CODES[name]
    for offset, value in enumerate(pattern):
        column = left + offset
        if east == 0 and offset >= 4:
            column = column + 1
        site.pillar(column, row - 3, RADIO, RADIO + 2, IRON)
        if value == "1":
            site.put(column, RADIO + 2, row - 3, LIGHT)
        site.put(column, RADIO + 3, row - 3, FRAME)
    if east == 0:
        site.pillar(0, row - 3, RADIO, RADIO + 3, FRAME)
    for column in (left, end):
        site.put(column, RADIO + 1, row - 2, "amethyst_cluster[facing=south]")
