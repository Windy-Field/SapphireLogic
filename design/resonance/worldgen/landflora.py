"""新地区的地表标志，中心是模板落在地面或水面的位置"""
import random

from pipeline.structure import Structure

BARK = "dark_oak_wood"
OCHRE = "oak_leaves[persistent=true]"
RUSSET = "acacia_leaves[persistent=true]"
WHITE = "calcite"
GLOW = "pearlescent_froglight"


def fork(name, height):
    """山脊上的天然音叉由同一条白石脉分出两根石指，夹着一枚蓝晶"""
    site = Structure(name)
    joint = height // 2
    site.pillar(0, 0, 0, joint, WHITE)
    for side in (-1, 1):
        site.put(0, 0, side, "diorite")
        site.put(side, 0, 0, "calcite")
        site.pillar(side, 0, joint - 1, joint + 1, WHITE)
        site.pillar(2 * side, 0, joint + 1, height, WHITE)
        site.put(2 * side, height + 1, 0, "smooth_quartz_slab")
    site.put(0, joint + 1, 0, "blue_terracotta")
    site.put(0, joint + 2, 0, "blue_stained_glass")
    site.put(0, joint + 3, 0, "blue_ice")
    site.put(0, joint + 4, 0, "amethyst_cluster")
    return site


def foliage(site, east, height, south, size, leaf, generator):
    """伞盖外沿呈不规则台阶，中间略微隆起"""
    for rise in (0, 1):
        radius = size - rise
        for east_offset in range(-radius, radius + 1):
            for south_offset in range(-radius, radius + 1):
                distance = east_offset * east_offset + south_offset * south_offset
                if distance > radius * radius + generator.randint(-2, 3):
                    continue
                x = east + east_offset
                z = south + south_offset
                if (x, height + rise, z) not in site.blocks:
                    site.put(x, height + rise, z, leaf)


def parasol(name, height, seed):
    """几级平展的铜色树冠长在木梭形枝条上，树下留空方便玩家通行"""
    tree = Structure(name)
    generator = random.Random(seed)
    tree.pillar(0, 0, 0, height - 1, "dark_oak_log")
    tips = [(4, height - 3, 1), (-4, height - 2, -1), (0, height - 4, -4)]
    for east, top, south in tips:
        base = top - 4
        for step in range(1, 5):
            x = round(east * step / 4)
            z = round(south * step / 4)
            tree.pillar(x, z, base + step - 1, base + step, BARK)
        foliage(tree, east, top, south, 3, RUSSET, generator)
    foliage(tree, 0, height, 0, 4, OCHRE, generator)
    return tree


def lotus(name, blossom):
    """莲座铺在水面上，半开的花瓣围着发光的花芯"""
    site = Structure(name)
    for x in range(-2, 3):
        for z in range(-2, 3):
            if x * x + z * z > 5 or (x == 0 and z > 0):
                continue
            site.put(x, 0, z, "dark_prismarine_slab")
    site.put(0, 0, 0, GLOW)
    for x, z in ((1, 0), (0, 1), (-1, 0), (0, -1)):
        site.put(x, 0, z, "white_stained_glass")
        site.put(x, 1, z, "smooth_quartz_slab")
    site.put(0, 1, 0, blossom)
    return site
