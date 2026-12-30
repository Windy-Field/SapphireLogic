"""将桥头整座谷地整理成可旋转的村庄。泉眼、河湾和农田随建筑一起搬迁"""
import math

from buildings import outskirts
from pipeline.inhabitants import Occupant
from pipeline.manifest import NAMESPACE
from worldgen import preview
from worldgen.distribution import Plot, VILLAGE
from worldgen.landmarks import register_structure
from worldgen.relief import BANK_Y, SEA_LEVEL

HABITATS = ["gleam_fields", "resonant_grove", "verdigris_flats", "copper_braids"]
RIVER_BOTTOM = SEA_LEVEL - 6
POOL_START = 35
POOL_END = 44


def watercourse(site):
    """北端连接水车的三段瀑布，南端在弧形石滩内收成一片池塘"""
    for z in range(-30, POOL_END + 1):
        for x in range(-9, 10):
            # 水源与河床封在村内，避免站在高处的村庄向山下漏水
            distance = abs(x)
            if z > POOL_START:
                distance = round(math.hypot(x, z - POOL_START))
            if z < -23:
                distance = max(distance, -z - 23)
            height = min(BANK_Y, RIVER_BOTTOM + distance)
            if height == BANK_Y:
                continue
            for y in range(height, BANK_Y + 1):
                if (x, y, z) in site.blocks:
                    continue
                state = "air"
                if y == height:
                    state = "gravel"
                    if y >= SEA_LEVEL:
                        state = "grass_block"
                elif y < SEA_LEVEL:
                    state = "water"
                site.put(x, y, z, state)


def settle(site, species):
    """只给自然生成的村庄写入实体，固定入口继续使用首次到访流程"""
    for animal in species:
        for x, y, z, angle, feet in animal.arrivals:
            point = (x, y, z)
            person = Occupant(NAMESPACE + ":" + animal.path, point, angle, animal.starting_items)
            site.occupants.append(person)
        for point in animal.animals:
            site.occupants.append(Occupant(NAMESPACE + ":" + animal.path, point))


def village(pack, site):
    """固定村落的分区模板已输出，余下改动只用于野外副本"""
    site.name = VILLAGE
    watercourse(site)
    outskirts.landscape(site)
    if pack.addon:
        settle(site, pack.species)
    else:
        preview.river_earth(site)
        site.occupants.append(Occupant("minecraft:sheep", (-19.5, 68, -5.5)))
        site.occupants.append(Occupant("minecraft:sheep", (-15.5, 68, -3.5)))
    biomes = []
    for region in HABITATS:
        biomes.append("sapphirelogic:" + region)
    plot = Plot("land", 60, 89, relief=13, margin=16, base=BANK_Y, clearance=384)
    register_structure(pack, site, pack.sites.villages, plot, biomes, extent=112)
