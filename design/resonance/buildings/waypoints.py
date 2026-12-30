"""蓝晶草甸的歇脚驿站和风蚀台地的观景台"""
from buildings.approach import approach, railings
from buildings.market import bed
from buildings.storage import cabinet
from buildings.timber import BASE, BEAM, CHAIN, HANGING, PLASTER, POST, RAIL, WOOD
from buildings.timber import beam, stair
from pipeline.structure import Structure
from treasure.survey import LOOKOUT, SHELTER

GROUND = -1
TILE = "waxed_exposed_cut_copper"
BORDER = "waxed_oxidized_cut_copper"
STONE = "polished_tuff"
STRIPES = ("orange_wool", "white_wool", "yellow_wool", "white_wool")


def waystation():
    """从前廊穿过正门，左侧炉灶和右侧制图桌之间留一条通往柜台的过道"""
    site = platform("waystation", 6)
    for row in (-4, 3):
        site.box((-5, 2, row), (5, 5, row), PLASTER)
        beam(site, (-5, 6, row), (5, 6, row))
        for column in (-5, -2, 2, 5):
            site.pillar(column, row, 2, 6, POST)
        for column in (-4, 3):
            site.box((column, 3, row), (column + 1, 4, row), "yellow_stained_glass")
    for column in (-5, 5):
        site.box((column, 2, -3), (column, 5, 2), PLASTER)
        site.box((column, 3, -2), (column, 4, 1), "yellow_stained_glass")
        beam(site, (column, 6, -4), (column, 6, 5))
    site.box((-1, 2, 3), (1, 4, 3), "air")
    beam(site, (-2, 5, 3), (2, 5, 3))
    station_roof(site)
    porch(site)
    windows(site)
    site.put(-4, 2, -2, "furnace[facing=east]")
    site.put(-4, 2, -1, "smoker[facing=east]")
    site.pillar(-4, -2, 3, 11, "bricks")
    site.put(-4, 11, -2, "brick_wall")
    site.put(-4, 12, -2, "brick_slab")
    site.put(4, 2, -2, "cartography_table")
    site.put(4, 2, -1, "crafting_table")
    rest_area(site)
    cabinet(site, SHELTER, WOOD, "bookshelf", BEAM + "[axis=x]")
    railings(site)
    return site


def rest_area(site):
    """两张床各留一格起身的位置，窗外种花，屋里从横梁上垂下灯笼"""
    beam(site, (-5, 6, 0), (5, 6, 0))
    for side in (-1, 1):
        bed(site, 4 * side, 2, "orange", 2)
        site.put(4 * side, 2, 0, WOOD)
        site.put(4 * side, 3, 0, "lantern")
        site.put(2 * side, 5, 0, HANGING)
        for row in (-2, -1, 0, 1):
            site.put(6 * side, 2, row, "grass_block")
            flower = "orange_tulip"
            if row in (-1, 0):
                flower = "oxeye_daisy"
            site.put(6 * side, 3, row, flower)
    for row in range(-1, 3):
        site.put(0, 2, row, "orange_carpet")
        for side in (-1, 1):
            site.put(side, 2, row, "yellow_carpet")


def station_roof(site):
    """铜瓦沿屋脊向两边逐层降低，封住前后两面三角形的山墙"""
    for column in range(-6, 7):
        height = 13 - abs(column)
        facing = "east"
        if column > 0:
            facing = "west"
        for row in (-4, 3):
            site.pillar(column, row, 7, height - 1, PLASTER)
            if column in (-2, 0, 2):
                site.pillar(column, row, 7, height - 1, POST)
        for row in range(-5, 5):
            material = TILE
            if row in (-5, 4) or abs(column) == 6:
                material = BORDER
            tile = stair(material, facing)
            if column == 0:
                tile = BORDER
            site.put(column, height, row, tile)
    for row in (-5, 4):
        face = row + 1
        if row > 0:
            face = row - 1
        site.put(0, 9, face, "sea_lantern")
        site.put(0, 9, row, "yellow_stained_glass")
        for height in (8, 10):
            site.put(0, height, row, "waxed_chiseled_copper")
        for column in (-1, 1):
            site.put(column, 9, row, TILE)


def windows(site):
    """窗台向外挑出一格，百叶窗贴墙打开，花箱紧靠墙脚"""
    for side in (-1, 1):
        facing = "east"
        if side < 0:
            facing = "west"
        column = 6 * side
        shutter = f"dark_oak_trapdoor[open=true,facing={facing}]"
        for row in (-3, 2):
            site.pillar(column, row, 3, 4, shutter)
            site.put(column, 2, row, BEAM)
        for row in range(-3, 3):
            site.put(column, 5, row, "dark_oak_slab[type=top]")
        for row in range(-2, 2):
            site.put(column, 1, row, "dark_oak_planks")
        for offset in (3, 4):
            site.put(side * offset, 2, 4, "dark_oak_slab[type=top]")
        site.put(side * 4, 3, 4, "potted_oxeye_daisy")
    beam(site, (-5, 6, -5), (5, 6, -5))
    for column in (-4, 4):
        site.put(column, 5, -5, HANGING)


def porch(site):
    """条纹雨篷向外垂一格，灯笼和铜铃挂在门外的横梁下"""
    for column in range(-5, 6):
        fabric = STRIPES[abs(column) % len(STRIPES)]
        site.put(column, 6, 4, fabric)
        site.put(column, 5, 5, fabric)
    for side in (-1, 1):
        site.pillar(5 * side, 5, 0, 4, POST)
        site.put(4 * side, 4, 5, HANGING)
        site.put(3 * side, 2, 5, RAIL)
        site.put(4 * side, 2, 5, RAIL)
    site.put(0, 4, 5, "bell[attachment=ceiling,facing=south]")


def wind_lookout():
    """两段折梯绕过塔心，东侧的石柜朝外开，登顶后四面都能眺望"""
    site = platform("wind_lookout", 5)
    for column in (-4, 4):
        for row in (-5, 4):
            site.pillar(column, row, 2, 10, BEAM)
            for height in (2, 6, 9):
                site.put(column, height, row, TILE)
            site.put(column, 11, row, STONE)
            site.put(column, 12, row, "lantern")
        beam(site, (column, 7, -5), (column, 7, 4))
        for row in (-3, 2):
            site.put(column, 6, row, CHAIN)
            site.put(column, 5, row, HANGING)
    for side in (-1, 1):
        for row in (-5, 4):
            site.put(3 * side, 9, row, BEAM)
            site.put(3 * side, 8, row, POST)
            site.put(2 * side, 9, row, POST)
        site.put(3 * side, 6, 4, CHAIN)
        site.put(3 * side, 5, 4, HANGING)
    site.pillar(0, 0, 2, 16, POST)
    for row in (-5, 4):
        beam(site, (-4, 7, row), (4, 7, row))
    lookout_stairs(site)
    lookout_trim(site)
    weather_vane(site)
    cabinet(site, LOOKOUT, STONE, "chiseled_tuff_bricks", "tuff_bricks", STONE)
    railings(site)
    return site


def lookout_stairs(site):
    """第一段沿西侧向北爬升，第二段向东接平台，平台上只在梯口留空"""
    site.box((-4, 10, -5), (4, 10, 4), WOOD)
    site.box((-3, 10, -4), (3, 10, -3), "air")
    for step in range(4):
        north = 1 - step
        east = step - 2
        for lane in (-3, -2):
            site.put(lane, 2 + step, north, stair("spruce", "north"))
        for row in (-4, -3):
            site.put(east, 6 + step, row, stair("spruce", "east"))
    site.box((-3, 5, -4), (-2, 5, -3), WOOD)
    site.box((2, 9, -4), (3, 9, -3), WOOD)
    for column in (2, 3):
        site.put(column, 10, -2, stair("spruce", "south"))
    for column in range(-3, 4):
        for row in (-5, 4):
            site.put(column, 11, row, RAIL)
    for row in range(-4, 4):
        for column in (-4, 4):
            site.put(column, 11, row, RAIL)
    site.box((-3, 11, -2), (0, 11, -2), RAIL)


def lookout_trim(site):
    """观景台下的铜檐托住挑梁，东西两面悬挂长短不一的风铃"""
    for side in (-1, 1):
        edge = 5 * side
        facing = "west"
        if side < 0:
            facing = "east"
        for row in range(-5, 5):
            site.put(edge, 9, row, stair(BORDER, facing))
            if row in (-5, 4):
                site.put(edge, 10, row, TILE)
                site.put(edge, 8, row, BEAM)
            else:
                site.put(edge, 10, row, "waxed_weathered_cut_copper_slab")
        for row in (-5, 4):
            site.put(4 * side, 1, row, BEAM)
            site.put(4 * side, 3, row, "waxed_chiseled_copper")
        for row in (-2, -1, 0, 1):
            bottom = 5
            if row in (-1, 0):
                bottom = 4
            site.pillar(edge, row, bottom + 1, 8, CHAIN)
            site.put(edge, bottom, row, "waxed_copper_lantern[hanging=true]")

    for row, facing in ((-6, "south"), (5, "north")):
        for column in range(-4, 5):
            site.put(column, 9, row, stair(BORDER, facing))
            site.put(column, 10, row, "waxed_weathered_cut_copper_slab")
        site.put(0, 9, row, "waxed_chiseled_copper")
        site.put(0, 8, row, CHAIN)
        site.put(0, 7, row, HANGING)
    # 指针嵌在木板中，北侧的两格留给登台的楼梯
    for column, row in ((-2, 0), (-1, 0), (1, 0), (2, 0), (0, -1), (0, 1), (0, 2)):
        site.put(column, 10, row, TILE)
    for column in (-1, 1):
        for row in (-1, 1):
            site.put(column, 10, row, BORDER)


def weather_vane(site):
    """长箭指向迎风的一端，箭尾缀着两条向下飘的长旗"""
    beam(site, (-5, 16, 0), (5, 16, 0), POST)
    for height in (15, 17):
        site.put(-4, height, 0, BORDER)
        site.put(-3, height, 0, BORDER)
        site.put(4, height, 0, TILE)
        site.put(5, height, 0, TILE)
    site.put(-5, 16, 0, BORDER)
    site.put(-6, 16, 0, BORDER)
    for height in (14, 18):
        site.put(-3, height, 0, BORDER)
    site.put(0, 16, 0, "sea_lantern")
    site.put(0, 17, 0, "waxed_lightning_rod[facing=up]")
    for offset in range(5):
        height = 16 - offset // 2
        site.put(6 + offset, height, 0, "orange_wool")
        site.put(6 + offset, height - 1, 0, "white_wool")


def platform(name, width):
    """石基与周围的草地齐平，门前只需两级台阶"""
    site = Structure(name)
    site.box((-width, GROUND, -5), (width, 0, 5), BASE)
    for column in (-width, width):
        for row in (-5, 0, 5):
            site.put(column, 0, row, "chiseled_tuff_bricks")
    site.box((-width, 1, -5), (width, 1, 5), WOOD)
    site.box((-width, 2, -5), (width, 13, 5), "air")
    approach(site, 6, 1, 2, 1, GROUND)
    # 最后一阶外再铺两行碎石，留出转身位置，也让门前的高花退到路边
    for row in (9, 10):
        for column in (-1, 0, 1):
            surface = "coarse_dirt"
            if column == 0:
                surface = "packed_mud"
            site.put(column, GROUND, row, surface)
            site.pillar(column, row, 0, 2, "air")
    return site
