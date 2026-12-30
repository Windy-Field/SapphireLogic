"""村外的稀疏树丛和芦苇，把村屋与天然草坡连在一起"""
import math
import random

from buildings.vale import tree_at
from worldgen.botany import LEAVES, PETALS
from worldgen.relief import BANK_Y, SEA_LEVEL, VALLEY_RADIUS

TREES = [
    (-23, -34, 11, PETALS), (-16, 34, 9, LEAVES),
    (17, -34, 11, LEAVES), (39, -17, 12, PETALS),
    (44, 3, 10, LEAVES), (42, -33, 10, LEAVES)
]
PLANTS = ["fern", "short_grass", "short_grass", "azure_bluet", "oxeye_daisy", "allium"]
DIRECTIONS = [(1, 0), (-1, 0), (0, 1), (0, -1)]


def landscape(site):
    """只在地基内部没有建筑的草坡种植，房屋、牧场和工作站保持原样"""
    generator = random.Random(3874)
    for x, z, height, leaves in TREES:
        tree_at(site, x, z, height, leaves)
    for x in range(-33, 52):
        for z in range(-43, 45):
            if math.hypot(x, z) <= VALLEY_RADIUS or abs(x) < 10:
                continue
            if x >= 10 and z >= 18 and z <= 39:
                continue
            if (x, BANK_Y, z) in site.blocks or (x, BANK_Y + 1, z) in site.blocks:
                continue
            if generator.random() < 0.21:
                site.put(x, BANK_Y + 1, z, generator.choice(PLANTS))
    reeds(site, generator)


def reeds(site, generator):
    """在池尾浅水旁点缀甘蔗与睡莲，空出木栈桥和水车下方的水道"""
    for z in range(28, 44):
        for x in range(-6, 7):
            if x > 1 and z < 39:
                continue
            waterline = (x, SEA_LEVEL - 1, z)
            surface = (x, SEA_LEVEL, z)
            if site.blocks.get(surface) != "air":
                continue
            block = site.blocks.get(waterline)
            if block == "water" and generator.random() < 0.08:
                site.put(x, SEA_LEVEL, z, "lily_pad")
            if block == "gravel" and generator.random() < 0.36:
                plant_cane(site, x, z, generator.randint(1, 3))


def plant_cane(site, x, z, height):
    """先确认旁边有水，再把砂砾换成能种甘蔗的沙子"""
    for east, south in DIRECTIONS:
        if site.blocks.get((x + east, SEA_LEVEL - 1, z + south)) == "water":
            site.put(x, SEA_LEVEL - 1, z, "sand")
            site.pillar(x, z, SEA_LEVEL, SEA_LEVEL + height - 1, "sugar_cane")
            return
