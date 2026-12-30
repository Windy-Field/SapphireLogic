"""桥边的石滩、石砌挡土墙和河边植被"""
import random

BANK_COVER = 0.42
BED_COVER = 0.40
STONES = ["mossy_cobblestone", "andesite", "stone", "cobblestone", "tuff"]
FLOWERS = ["fern", "azure_bluet", "allium", "poppy", "firefly_bush", "oxeye_daisy"]


def shore(site):
    """错开两岸的岩台，让河流在桥洞收束，岸边留出小片草地"""
    generator = random.Random(360)
    planting = random.Random(1213)
    for side in (-1, 1):
        for z in range(-12, 28):
            if side > 0 and z <= 3:
                continue
            if 6 <= z <= 14:
                continue

            lip = generator.choice([4, 5, 5, 6])
            if z in (4, 5, 15, 16):
                lip = 4
            if z in (-8, -7, -6, 18, 19, 20):
                lip = 6
            if z > 21:
                lip = generator.choice([4, 5, 6])
            rock_shelf(site, generator, planting, side, z, lip)
    for x, z in [(-3, 5), (4, 17), (-4, -7), (-5, -8), (3, 20), (4, 19), (-4, 21)]:
        if (x, 63, z) not in site.blocks and abs(x) <= 4:
            site.put(x, 64, z, "lily_pad")


def rock_shelf(site, generator, planting, side, z, lip):
    """水线处增加卵石和半砖，上层种低矮的植物"""
    for offset in range(lip, 9):
        x = offset * side
        height = min(66, 64 + (offset - lip) // 2)
        if offset == 8:
            height = 66
        if offset == lip:
            height = generator.choice([63, 64])
        site.pillar(x, z, 61, height, generator.choice(STONES))
        site.pillar(x, z, height + 1, 67, "air")
        if height == 63:
            site.put(x, 64, z, "mossy_cobblestone_slab")
        elif generator.random() < 0.6:
            site.put(x, height, z, "grass_block")
            # 种植和造地分开抽取，稀疏河岸的花草时保留原有的水线
            flower = generator.choice(FLOWERS)
            if planting.random() < BANK_COVER:
                site.put(x, height + 1, z, flower)
        elif generator.random() < 0.4:
            site.put(x, height + 1, z, "andesite_slab")


def flower_bed(site, x, z, seed):
    """用三种花色组成小簇，沿着草地边界避开建筑和小径"""
    generator = random.Random(seed)
    color = generator.choice(["pink_tulip", "allium", "cornflower", "lily_of_the_valley"])
    for east in range(x - 2, x + 3):
        for south in range(z - 2, z + 3):
            if (east, 67, south) in site.blocks or (east, 68, south) in site.blocks:
                continue
            if generator.random() > BED_COVER:
                continue
            flower = generator.choice([color, color, "oxeye_daisy", "short_grass", "flowering_azalea"])
            site.put(east, 68, south, flower)
