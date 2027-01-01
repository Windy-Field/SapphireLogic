"""末班站的对称地坪、双层站台、高架桥和升降井"""
from buildings.approach import approach
from buildings.masonry import BRICK, COPPER, DARK, GOLD, LIGHT, TEAL
from buildings.timber import stair
from buildings.waterworks import landing

GROUND = -1
FLOOR = 1
DECK = FLOOR + 1
RISE = 5
UPPER = FLOOR + RISE
WIDTH = 31
LENGTH = 26
HEIGHT = 39
DESK = 22
CENTER_ROW = -14
LIFT = 17
LIFT_ROW = 6
FRAME = "waxed_weathered_cut_copper"
IRON = "polished_deepslate"
BASE = "tuff_bricks"
PANEL = "polished_tuff"
GRATE = "waxed_exposed_copper_grate"
STRIPE = "yellow_terracotta"
SIDES = (-1, 1)


def foundation(site):
    """保留入口和后厅的同一条中轴，中央检修坑与高处的通路分层"""
    site.box((-WIDTH, DECK, -LENGTH), (WIDTH, HEIGHT, LENGTH), "air")
    site.box((-WIDTH, GROUND, -LENGTH), (WIDTH, FLOOR, LENGTH), BASE)
    for east in range(-WIDTH, WIDTH + 1):
        for row in range(-LENGTH, LENGTH + 1):
            site.put(east, FLOOR, row, paving(abs(east), row))
    for side in SIDES:
        parapet(site, side)
        platform(site, side)
        shaft(site, side)
        for end in SIDES:
            steps(site, side, end)
    bridge(site)
    rear_deck(site)
    approach(site, LENGTH, FLOOR, 5, 1, GROUND)


def paving(column, row):
    """深色检修轨夹着铜轨和灯带，机位下用层层错开的折角嵌一枚菱形徽记"""
    if column == WIDTH or abs(row) == LENGTH:
        return IRON
    if column == 7 or column == 12:
        if row % 6 == 0:
            return LIGHT
        return COPPER
    if column in (6, 8, 13):
        return DARK
    if column in (9, 10, 11):
        if row % 6 == 0:
            return GOLD
        if row % 6 in (1, 5):
            return IRON
        return PANEL
    distance = column + abs(row)
    if distance <= 6:
        if distance in (0, 4):
            return LIGHT
        if distance in (1, 5):
            return COPPER
        return TEAL
    if column <= 5:
        if column == 5:
            return FRAME
        if abs(row) >= 9 and (abs(row) + column) % 6 == 0:
            return STRIPE
        if column in (0, 4):
            return "smooth_stone"
        return "polished_andesite"
    if abs(row) % 6 == 0 or column % 6 == 0:
        return BRICK
    if column >= 26:
        return TEAL
    return "polished_andesite"


def parapet(site, side):
    """外墙的灯柱交替使用石座和铜檐，正门保留十一格宽的台阶"""
    for row in range(-LENGTH, LENGTH + 1):
        site.put(side * WIDTH, DECK, row, BRICK)
        if row % 6 == 0:
            beacon(site, side * WIDTH, row, DECK)
    for column in range(1, WIDTH):
        for end in SIDES:
            if end == 1 and column <= 6:
                continue
            site.put(side * column, DECK, end * LENGTH, BRICK)
            if column % 6 == 1:
                beacon(site, side * column, end * LENGTH, DECK)
    site.put(0, DECK, -LENGTH, BRICK)


def beacon(site, east, row, height):
    """方灯下压一圈旧铜，顶盖承托避雷针"""
    site.put(east, height, row, IRON)
    site.put(east, height + 1, row, COPPER)
    site.put(east, height + 2, row, LIGHT)
    site.put(east, height + 3, row, "waxed_oxidized_cut_copper_slab")


def platform(site, side):
    """铜边和灯带与地面齐平，给横移和钩索拉拽留出通路"""
    west = min(15 * side, 30 * side)
    east = max(15 * side, 30 * side)
    site.box((west, UPPER, -11), (east, UPPER, 13), PANEL)
    for row in range(-11, 14):
        site.put(15 * side, UPPER, row, COPPER)
        site.put(16 * side, UPPER, row, FRAME)
        site.put(29 * side, UPPER, row, FRAME)
        site.put(30 * side, UPPER, row, DARK)
        if row in (-9, -3, 3, 9):
            site.put(15 * side, UPPER, row, LIGHT)
        if row in (-10, -5, 0, 12):
            for column in (16, 24, 29):
                site.pillar(side * column, row, DECK, UPPER - 1, BRICK)
                site.put(side * column, DECK + 1, row, GOLD)
                site.put(side * column, UPPER - 1, row, LIGHT)
            site.box((west, UPPER - 1, row), (east, UPPER - 1, row), IRON)
    for column in range(15, 31):
        for row in (-11, 13):
            site.put(side * column, UPPER, row, FRAME)
    for column in (17, 18, 19, 20):
        site.put(side * column, UPPER, 2, STRIPE)
    for row in (-7, 7):
        for column in range(20, 30):
            site.put(column * side, UPPER, row, COPPER)
            if column % 4 == 0:
                site.put(column * side, UPPER, row, LIGHT)


def rear_deck(site):
    """后方报台横跨值班室，前沿面向中央的零号，左右两条平桥通往侧台"""
    site.box((-14, UPPER, -18), (14, UPPER, -8), PANEL)
    for side in SIDES:
        for row in range(-18, -7):
            site.put(14 * side, UPPER, row, FRAME)
            site.put(9 * side, UPPER, row, COPPER)
        for column in range(1, 15):
            east = column * side
            site.put(east, UPPER, -8, COPPER)
            if column in (4, 8, 12):
                site.put(east, UPPER, -8, LIGHT)
            if column > 7:
                site.put(east, UPPER, -10, FRAME)
        for column in (8, 13):
            for row in (-9, -14):
                site.pillar(side * column, row, DECK, UPPER - 1, IRON)
                site.put(side * column, UPPER - 1, row, GOLD)
                site.put(side * column, DECK + 1, row, FRAME)
        for column in range(4, 13):
            site.put(side * column, UPPER - 1, -8, BRICK)
        site.put(side * 5, UPPER - 2, -8, "lantern[hanging=true]")
    site.put(0, UPPER, -8, LIGHT)


def shaft(site, side):
    """上下两座五乘五平台的机头对齐，井底再让出一格供实体吊篮起步"""
    column = side * LIFT
    site.box((column - 1, FLOOR, 4), (column + 1, UPPER + 3, 5), "air")
    site.box((column - 1, FLOOR - 1, 4), (column + 1, FLOOR - 1, 5), GRATE)
    for height in (FLOOR, UPPER):
        landing(site, height, column, LIFT_ROW, "north")
    for rail in (column - 2, column + 2):
        site.pillar(rail, 5, DECK, UPPER - 1, FRAME)
        site.put(rail, 5, UPPER, LIGHT)
        site.put(rail, 5, UPPER + 1, COPPER)
        site.pillar(rail, 4, DECK, UPPER - 1, "iron_chain")
        site.put(rail, 4, UPPER, GOLD)
    site.put(column, UPPER, 11, LIGHT)


def steps(site, side, end):
    """吊篮有人时也能走楼梯，南侧连入口，北侧直达值班室"""
    facing = "north"
    edge = 13
    if end < 0:
        facing = "south"
        edge = -11
    for offset in range(RISE):
        row = edge + end * (offset + 1)
        height = UPPER - offset
        for column in range(16, 21):
            east = column * side
            site.pillar(east, row, DECK, height - 1, BASE)
            site.put(east, height, row, stair("polished_tuff", facing))
        for column in (15, 21):
            east = side * column
            site.pillar(east, row, DECK, height, IRON)
            site.put(east, height + 1, row, COPPER)
            if offset == 0 or offset == RISE - 1:
                site.put(east, height + 2, row, "lantern")


def bridge(site):
    """桥面两头接报台，中央抬高三格，入场时能从桥拱下直接看到报务员"""
    for east in range(-14, 15):
        column = abs(east)
        height = UPPER + 3
        material = PANEL
        if column >= 12:
            height = UPPER
        elif column >= 9:
            height = UPPER + 12 - column
            facing = "west"
            if east < 0:
                facing = "east"
            material = stair("polished_tuff", facing)
        for row in range(8, 13):
            site.put(east, height, row, material)
            site.put(east, height - 1, row, IRON)
        for row in (8, 12):
            site.put(east, height, row, FRAME)
            if column % 4 == 0:
                site.put(east, height, row, LIGHT)
            site.put(east, height - 1, row, COPPER)
        if column >= 12:
            site.pillar(east, 12, DECK, height - 2, BRICK)
            site.put(east, 12, DECK + 1, FRAME)
        elif column >= 7:
            site.put(east, height - 2, 12, IRON)
        if column in (0, 5, 10):
            site.put(east, height - 2, 11, "lantern[hanging=true]")
