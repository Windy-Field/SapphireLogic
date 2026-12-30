"""以桥头为起点，把河道两边的村屋、步道和花地放进同一张方格图"""
import math
import random

from pipeline import notices
from pipeline.arrival import Arrival, function
from buildings import altar, farmstead, market
from buildings.approach import railings
from worldgen.botany import LEAVES, PETALS, bell_tree
from buildings.hamlet import beacon_tower, lodge, stone_bridge
from buildings.mill import mill
from worldgen.relief import BANK_Y, VALLEY_RADIUS
from buildings.riverbank import flower_bed, shore
from pipeline.structure import Structure
from pipeline.tiles import write_tiles
from treasure.chances import FirstVisit
from treasure.rewards import BRIDGE
from treasure.legacy import upgrade_bridge
from buildings.timber import HANGING, POST, RAIL

# 小路两旁留出开阔草地，较集中的花色留给花床和窗台
MEADOW_COVER = 0.16
FLOWERS = ["pink_tulip", "allium", "azure_bluet", "oxeye_daisy", "cornflower", "pink_petals"]
PATH = ["dirt_path", "dirt_path", "coarse_dirt", "rooted_dirt", "packed_mud", "gravel"]
TREES = [
    (-27, -6, 12, LEAVES), (-11, -25, 10, PETALS), (-23, 16, 11, PETALS),
    (-22, 24, 10, LEAVES), (27, 8, 12, LEAVES), (25, 16, 10, PETALS),
    (29, -4, 11, LEAVES), (23, -25, 10, LEAVES)
]


def path(site, generator, points):
    """连接路标，路心连续，路边混入零碎石子和泥地"""
    for index in range(1, len(points)):
        start_x, start_z = points[index - 1]
        end_x, end_z = points[index]
        length = max(abs(end_x - start_x), abs(end_z - start_z))
        for step in range(length + 1):
            x = round(start_x + (end_x - start_x) * step / length)
            z = round(start_z + (end_z - start_z) * step / length)
            for east in range(-1, 2):
                for south in range(-1, 2):
                    if abs(east) + abs(south) == 2 and generator.random() < 0.53:
                        continue
                    site.put(x + east, BANK_Y, z + south, generator.choice(PATH))


def lamp(site, x, z, direction):
    """路灯的木臂伸向道路，灯笼下留两格通行空间"""
    site.put(x, 68, z, "stone_brick_wall")
    site.pillar(x, z, 69, 71, RAIL)
    site.put(x + direction, 71, z, RAIL)
    site.put(x + direction, 70, z, HANGING)


def walkways(site, generator):
    """把鹿舍、磨坊和信标塔接到桥头"""
    path(site, generator, [(-12, 10), (-18, 8), (-23, 5), (-25, 2), (-25, -12), (-18, -12), (-18, -14)])
    path(site, generator, [(-17, 7), (-17, 1)])
    path(site, generator, [(-25, -4), (-23, -4)])
    path(site, generator, [(12, 10), (16, 9), (19, 5), (21, -1), (23, -5), (23, -8)])
    path(site, generator, [(20, 1), (16, -2), (15, -5), (13, -7)])
    path(site, generator, [(15, 9), (15, 11)])
    path(site, generator, [(-13, 10), (-15, 15), (-19, 18)])
    for x, z, direction in [(-20, 5, -1), (-14, 14, -1), (-27, -2, 1), (17, 4, 1), (19, -4, 1), (17, 12, -1)]:
        lamp(site, x, z, direction)


def crystals(site, x, y, z):
    """用廉价的蓝色陶瓦与各色玻璃包裹荧石，不放置矿物储存块"""
    for east, south, height in [(0, 0, 4), (1, 0, 2), (-1, 1, 2), (0, 1, 1), (-1, 0, 1)]:
        column = x + east
        row = z + south
        site.pillar(column, row, y - 1, y + height - 2, "blue_terracotta")
        site.put(column, y + height - 1, row, "blue_stained_glass")
        site.put(column, y + height, row, "light_blue_stained_glass")
    site.put(x, y + 1, z, "sea_lantern")
    site.put(x, y + 2, z, "light_blue_concrete")
    for east, south in [(-1, -1), (1, 1), (0, 2)]:
        site.put(x + east, y, z + south, "amethyst_cluster")


def tree_at(site, x, z, height, leaves):
    """让铃树沿着小路外侧生长，避开已有的屋檐和石墙"""
    tree = bell_tree("tree", height, leaves, x + z * 340)
    for point, block in tree.blocks.items():
        east, high, south = point
        position = (x + east, BANK_Y + 1 + high, z + south)
        if position not in site.blocks:
            site.put(x + east, BANK_Y + 1 + high, z + south, block)
    for east, south in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
        if (x + east, 68, z + south) not in site.blocks:
            site.put(x + east, 68, z + south, POST)


def trim_shrubs(site):
    """庭院和花床落成后，统一移开栅栏边能让村民跳进鹿舍的高灌木"""
    for point, plant in site.blocks.items():
        if plant != "flowering_azalea":
            continue
        x, y, z = point
        for east in range(x - 2, x + 3):
            for south in range(z - 2, z + 3):
                neighbor = site.blocks.get((east, y, south), "air")
                if neighbor.startswith(RAIL):
                    site.put(x, y, z, "fern")


def garden(site, generator):
    """低矮的花草避开已铺设的小路，河滩由萤火虫灌木和芦苇点亮"""
    for x in range(-33, 34):
        for z in range(-32, 33):
            if math.hypot(x, z) > VALLEY_RADIUS or abs(x) < 6:
                continue
            if abs(x) < 9 and abs(z) > 16:
                continue
            if abs(x) == 9 and abs(z) > 20:
                continue
            ground = min(BANK_Y, 58 + abs(x))
            if (x, ground, z) in site.blocks or (x, ground + 1, z) in site.blocks:
                continue
            if generator.random() > MEADOW_COVER:
                continue
            plant = "short_grass"
            if generator.random() < 0.35:
                plant = generator.choice(FLOWERS)
            if abs(x) <= 7:
                plant = generator.choice(["fern", "firefly_bush", "oxeye_daisy"])
            if abs(x) > 26 and generator.random() < 0.15:
                plant = "flowering_azalea"
            if z < -25 and abs(x) <= 14:
                continue
            site.put(x, ground + 1, z, plant)


def build_vale(powered=False):
    """生成一份整体布局，先建地面与房屋，再补树木和装饰"""
    site = Structure("echo_vale")
    generator = random.Random(1414)
    shore(site)
    walkways(site, generator)
    mill(site, powered)
    lodge(site)
    stone_bridge(site)
    beacon_tower(site)
    for x, z in [(-11, 3), (10, 13), (-17, 20)]:
        site.put(x, 68, z, "mossy_cobblestone")
        site.put(x, 69, z, "lantern")
    for x, z, height, leaves in TREES:
        tree_at(site, x, z, height, leaves)
    for x, z in [(-10, 24), (11, 24), (-11, 18), (-14, 4), (11, 16), (12, 1), (27, 0), (-26, 11)]:
        crystals(site, x, BANK_Y + 1, z)
    beds = [(-12, 12), (-18, 12), (-20, 3), (18, 0), (12, 6), (22, 12), (16, 24), (-13, -12)]
    for x, z in beds:
        flower_bed(site, x, z, x + z * 100)
    garden(site, generator)
    site.put(-5, 63, 10, "mossy_stone_bricks")
    for z in (9, 11):
        site.put(-5, 64, z, "mossy_stone_bricks")
    BRIDGE.place(site)
    market.add_furniture(site)
    farmstead.build(site)
    trim_shrubs(site)
    railings(site)
    return site


def export_vale(pack):
    """写出固定入口后返回村庄模板，野外村庄复用房屋、道路和箱子"""
    site = build_vale(powered=pack.addon is not None)
    if pack.addon:
        altar.place(pack, site)
    supplies = FirstVisit(pack, "echo_vale")
    fixed = supplies.prepare(site, (0, 0, 0))
    commands = write_tiles(pack, fixed, "vale")
    commands.append('data modify storage sapphirelogic:echo_vale farm_ready set value 1b')
    upgrade_bridge(pack)
    for animal in pack.species:
        commands.extend(animal.summons())
    if not pack.with_logic:
        commands.append("summon minecraft:sheep -19.5 68 -5.5 {Color:12b}")
        commands.append("summon minecraft:sheep -15.5 68 -3.5")
    supplies.finish(commands)
    welcome = [
        "function sapphirelogic:resonance/treasure/echo_vale",
        "function sapphirelogic:resonance/treasure/upgrade_bridge",
        "tp @s -13.5 68 10.5 -143 9",
        "title @s subtitle " + notices.MILL,
        "title @s title " + notices.VALE,
        "tellraw @s " + notices.LEAVE
    ]
    if pack.species:
        market.setup_market(pack)
        welcome.insert(0, "function sapphirelogic:resonance/echo_vale/furnish")
        welcome.insert(1, "function sapphirelogic:resonance/echo_vale/residents")
        welcome[-1] = "tellraw @s " + notices.RETURN
        prepare = [
            "execute unless dimension sapphirelogic:resonance run return fail",
            "execute unless data storage sapphirelogic:echo_vale ready run function sapphirelogic:resonance/echo_vale/build",
            "execute unless data storage sapphirelogic:echo_vale ready run return fail"
        ]
        prepare.extend(welcome[:4])
        function(pack, "echo_vale/prepare", prepare)
    visit = Arrival(pack, "echo_vale", "sl_vale_visit", "0 68 0", (-36, -44, 53, 47))
    visit.write("land", "-13.5 89 10.5 -143 15", welcome, commands)
    print("Echo Vale template cells:", len(site.blocks))
    return site
