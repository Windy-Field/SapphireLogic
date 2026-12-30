"""东岸下游的田庄。三家店都朝向同一条街，田埂、码头和染布架从街上分开"""
from buildings.market import bed
from buildings.storage import cabinet
from buildings.timber import House, POST, RAIL, HANGING, WOOD, beam, canopy
from treasure.expedition import COTTAGES

HOUSES = (14, 30, 46)
CROPS = (("wheat", 7), ("carrots", 7), ("potatoes", 7), ("beetroots", 3))
AWNING = ("cyan_wool", "white_wool", "blue_wool", "white_wool", "cyan_wool")


def build(site):
    """先铺路，再安放可认领的床和工作台，物资箱放在后墙正中"""
    street(site)
    for index in range(len(HOUSES)):
        cottage(site, HOUSES[index], COTTAGES[index])
    fields(site)
    wharf(site)
    loom(site)


def street(site):
    """从信标塔东侧绕到新街，留出两格以上的步行宽度"""
    for x in range(19, 22):
        for z in range(13, 33):
            if site.blocks.get((x, 68, z), "air") in ("air", "short_grass", "fern", "oxeye_daisy", "azure_bluet"):
                site.put(x, 67, z, "dirt_path")
                site.put(x, 68, z, "air")
    for x in range(10, 51):
        for z in range(31, 34):
            site.put(x, 67, z, "dirt_path")
            site.put(x, 68, z, "air")
    for x in (20, 38):
        for z in (26, 36):
            site.pillar(x, z, 68, 71, POST)
            site.put(x, 72, z, "waxed_oxidized_cut_copper_slab")
            for side in (-1, 1):
                site.put(x + side, 71, z, RAIL)
                site.put(x + side, 70, z, HANGING)
    site.put(35, 68, 31, "bell[attachment=floor,facing=south]")


def cottage(site, x, chest):
    """门扇朝街，卧室在内侧，不让村民为了上床绕过箱子"""
    site.box((x - 4, 68, 23), (x + 4, 72, 30), "air")
    house = House(x, 23, 30, 4, 1)
    house.build(site)
    canopy(site, x, 30, 2)
    for z in (31, 32, 33):
        site.put(x, 67, z, "spruce_planks")
    colors = {14: "light_blue", 30: "orange", 46: "purple"}
    bed(site, x - 2, 25, colors[x])
    site.put(x, 68, 30, "spruce_door[facing=south,half=lower]")
    site.put(x, 69, 30, "spruce_door[facing=south,half=upper]")
    contents = {14: "barrel[facing=south]", 30: "hay_block", 46: "blue_wool"}
    cabinet(site, chest, contents[x], "bookshelf", "spruce_planks")
    site.put(x, 71, 24, "lantern")
    for side in (-1, 1):
        site.put(x + 3 * side, 68, 31, "spruce_log")
        site.put(x + 3 * side, 69, 31, "potted_azure_bluet")


def fields(site):
    """两块田各有中心水源，最远的耕地距水不超过四格"""
    for x in range(21, 40):
        for z in range(34, 45):
            site.put(x, 66, z, "dirt")
            site.put(x, 67, z, "dirt_path")
            site.put(x, 68, z, "air")
    for center in (25, 35):
        for x in range(center - 3, center + 4):
            for z in range(35, 44):
                if x == center and z == 39:
                    site.put(x, 67, z, "water")
                    site.put(x, 68, z, "lily_pad")
                    continue
                crop, maximum = CROPS[(z - 35) // 3]
                if center == 35 and z > 40:
                    crop, maximum = CROPS[3]
                age = maximum - (x + 3 * z) % 3
                if x in (28, 32) or z == 35:
                    age = maximum
                site.put(x, 67, z, "farmland[moisture=7]")
                site.put(x, 68, z, f"{crop}[age={age}]")
    compost_shelter(site)
    for x in (21, 39):
        for z in (34, 39, 44):
            site.put(x, 67, z, "stripped_spruce_log")
            site.put(x, 68, z, RAIL)
            site.put(x, 69, z, "lantern")
    for x in (26, 27, 33, 34):
        site.put(x, 68, 31, "hay_block")
    site.put(26, 69, 31, "hay_block")
    site.put(34, 69, 31, "hay_block")


def compost_shelter(site):
    """在工作站上方留一格，农夫能从田埂使用桶，无法跳上桶沿再踩进地里"""
    site.put(29, 67, 37, WOOD)
    site.put(29, 68, 37, "composter")
    for z in (36, 38):
        site.put(29, 67, z, WOOD)
        site.pillar(29, z, 68, 69, RAIL)
    for z in range(36, 39):
        site.put(29, 70, z, "spruce_slab[type=bottom]")
        site.put(30, 70, z, "spruce_trapdoor[half=top,facing=east]")


def wharf(site):
    """晒网架和系船柱沿河伸出，木桶也是渔夫的工作台"""
    for x in range(3, 16):
        for z in range(34, 38):
            site.put(x, 67, z, WOOD)
            site.put(x, 68, z, "air")
    for x in (3, 8, 13):
        for z in (34, 37):
            site.pillar(x, z, 59, 68, "spruce_log")
            site.put(x, 69, z, "lantern")
    site.put(12, 68, 35, "barrel[facing=south]")
    for x in (6, 10):
        site.pillar(x, 37, 68, 71, POST)
    beam(site, (6, 72, 37), (10, 72, 37))
    for x in (7, 8, 9):
        site.put(x, 71, 37, "spruce_trapdoor[open=true,facing=south]")
        site.put(x, 70, 37, "spruce_trapdoor[open=true,facing=south]")


def loom(site):
    """街边设织布机和彩色遮棚，两幅晾晒的布沿河风垂下"""
    site.put(46, 68, 35, "loom[facing=north]")
    for x in (44, 48):
        for z in (35, 38):
            site.pillar(x, z, 68, 71, POST)
    for index in range(len(AWNING)):
        x = 44 + index
        level = 72
        if index in (0, 4):
            level = 71
        site.box((x, level, 35), (x, level, 38), AWNING[index])
    for x in (45, 47):
        site.pillar(x, 38, 69, 71, "light_blue_wool")
        site.put(x, 68, 38, "blue_wool")
    site.put(46, 71, 36, HANGING)
