"""在适合生长的地面放置垂枝树、晶石和低矮的花丛"""
import random

from pipeline.structure import Structure
from worldgen.preview import COVER
from worldgen.landflora import fork, lotus, parasol

BARK = "stripped_dark_oak_log"
LEAVES = "oak_leaves[persistent=true]"
PETALS = "cherry_leaves[persistent=true]"
PURPLE = "flowering_azalea_leaves[persistent=true]"
ROOT = "dark_oak_wood"
GLOW = "ochre_froglight"


def branch(tree, start, end):
    """连接两段枝干，枝干在树冠内部收束"""
    first, base, front = start
    last, top, back = end
    distance = max(abs(last - first), abs(top - base), abs(back - front), 1)
    for step in range(distance + 1):
        progress = step / distance
        x = round(first + (last - first) * progress)
        y = round(base + (top - base) * progress)
        z = round(front + (back - front) * progress)
        tree.put(x, y, z, ROOT)


def crown(tree, center, width, leaf, generator):
    """叶团上小下大，最外层留出空隙，一部分叶尖垂到树下"""
    east, top, south = center
    for rise in range(-1, 3):
        spread = width
        if rise == -1 or rise == 1:
            spread = width - 0.6
        if rise == 2:
            spread = width - 1.65
        for x in range(-width, width + 1):
            for z in range(-width, width + 1):
                radius = (x * x + z * z) ** 0.5
                if radius > spread + generator.uniform(-0.45, 0.35):
                    continue
                point = (east + x, top + rise, south + z)
                if point in tree.blocks:
                    continue
                color = leaf
                if leaf == LEAVES and generator.random() < 0.08:
                    color = PURPLE
                tree.put(east + x, top + rise, south + z, color)
                if rise == 0 and radius > width - 0.8 and generator.random() < 0.27:
                    length = generator.randint(1, 4)
                    for drop in range(1, length + 1):
                        hanging = (east + x, top - drop, south + z)
                        if hanging not in tree.blocks:
                            tree.put(east + x, top - drop, south + z, leaf)


def bell_tree(name, height, leaves, seed):
    """扭曲主干伸出四个树冠，枝下长出一对发光的铃果"""
    tree = Structure(name)
    generator = random.Random(seed)
    tree.pillar(0, 0, 0, height - 4, BARK)
    branch(tree, (0, height - 4, 0), (1, height, 0))
    tips = [(1, height, 0), (-3, height - 2, 1), (2, height - 3, 3), (0, height - 2, -3)]
    branch(tree, (0, height - 7, 0), (3, height - 4, 2))
    branch(tree, (0, height - 6, 0), (-3, height - 3, 1))
    for tip in tips:
        branch(tree, (0, height - 5, 0), tip)
    for tip in tips:
        crown(tree, tip, 3, leaves, generator)
    for x, y, z in tips[1:3]:
        tree.put(x, y - 1, z, ROOT)
        tree.put(x, y - 2, z, "dark_oak_fence")
        tree.put(x, y - 3, z, GLOW)
        tree.put(x, y - 4, z, "amethyst_cluster[facing=down]")
    return tree


def shard(name, height):
    """一簇大小不一的晶体，较短晶体用不同朝向打破对称"""
    cluster = Structure(name)
    for x, z, extra in [(0, 0, 0), (1, 0, -2), (0, -1, -1), (-1, 1, -2)]:
        top = max(0, height + extra)
        cluster.pillar(x, z, 0, top, "light_blue_stained_glass")
        if top > 1:
            cluster.pillar(x, z, 0, top - 2, "blue_terracotta")
        cluster.put(x, top + 1, z, "amethyst_cluster")
    cluster.put(0, 1, 0, "pearlescent_froglight")
    return cluster


def feature(pack, name, models, count, chance, surface="minecraft:grass_block"):
    """按模板、出现次数和支撑方块筛选落点，旋转方向由原版选择"""
    choices = []
    for model in models:
        key = "grove/" + model.name
        pack.files["data/sapphirelogic/structure/" + key + ".nbt"] = model.encode()
        choices.append({"data": {"id": "sapphirelogic:" + key}, "weight": 1})
    path = "vale/" + name
    pack.json("worldgen/feature/" + path, {
        "type": "minecraft:template", "templates": choices,
        "processors": "sapphirelogic:vale/preserve"
    })
    tests = [{"type": "minecraft:matching_blocks", "blocks": surface, "offset": [0, -1, 0]}]
    for x, z in [(0, 0), (-2, 0), (2, 0), (0, -2), (0, 2)]:
        tests.append({"type": "minecraft:matching_block_tag", "tag": "minecraft:air", "offset": [x, 1, z]})
    if not pack.addon:
        # 独立预览用草皮下的缠根泥土识别村落，避免在院子里长出整棵树
        soil = {"type": "minecraft:matching_blocks", "blocks": "minecraft:" + COVER, "offset": [0, -2, 0]}
        tests.append({"type": "minecraft:not", "predicate": soil})
    # 高大的树冠还要检查周边的屋顶和山壁，避免从工坊柱脚穿出
    if name in ("bells", "sparse", "umbrellas", "twilight", "willows"):
        for x, z in ((-5, 0), (5, 0), (0, -5), (0, 5)):
            tests.append({"type": "minecraft:matching_block_tag", "tag": "minecraft:air", "offset": [x, 6, z]})
    placement = [
        {"type": "minecraft:count", "count": count},
        {"type": "minecraft:rarity_filter", "chance": chance},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
        {"type": "minecraft:biome"},
        {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": tests}}
    ]
    if pack.addon:
        placement.append({"type": "sapphirelogic_resonance:outside_buildings"})
    pack.json("worldgen/placed_feature/" + path, {"feature": "sapphirelogic:" + path, "placement": placement})


def build_groves(pack):
    """同一批植物按气候以不同的密度分布"""
    blue = bell_tree("blue_bell", 11, LEAVES, 25)
    tall = bell_tree("tall_bell", 14, LEAVES, 8)
    rose = bell_tree("rose_bell", 10, PETALS, 16)
    feature(pack, "bells", [blue, tall, rose], 5, 1)
    feature(pack, "sparse", [blue, rose], 1, 2)
    feature(pack, "needles", [shard("shards", 3), shard("crown", 6)], 1, 2)
    feature(pack, "forks", [fork("low_fork", 10), fork("high_fork", 15)], 1, 2)
    feature(pack, "umbrellas", [parasol("copper", 10, 4), parasol("amber", 13, 37)], 2, 1)
    flowers = [lotus("dew", "amethyst_cluster"), lotus("mist", "white_stained_glass")]
    feature(pack, "water_bloom", flowers, 1, 2, "minecraft:water")
