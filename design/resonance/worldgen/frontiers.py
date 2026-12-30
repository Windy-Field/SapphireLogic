"""暮铃林、琥珀苇泽和风蚀台地的树冠、石脊与成片花草"""
import random

from pipeline.manifest import NAMESPACE
from pipeline.structure import Structure
from worldgen.botany import LEAVES, PETALS, branch, crown, feature

WILLOW_BARK = "mangrove_wood"
NIGHT_BARK = "dark_oak_wood"
SOILS = ["minecraft:grass_block", "minecraft:moss_block", "minecraft:dirt"]
# 每个区块只安排两三簇，草皮、树根和水面会继续筛掉不合适的落点
PATCHES = [("dusk_bell", "allium", 2), ("amber_reed", "fern", 3), ("windplume", "azure_bluet", 2)]
ATTEMPTS_PER_PATCH = 5
PATCH_RADIUS = 5


def twilight_tree(name, height, seed):
    """高处展开蓝紫色树冠，钟形花序从枝头垂下，林下留出步行空间"""
    site = Structure(name)
    randomizer = random.Random(seed)
    site.pillar(0, 0, 0, height - 3, NIGHT_BARK)
    for x, z in ((-1, 0), (1, 0), (0, 1), (0, -1)):
        site.put(x, 0, z, "moss_block")
    tops = [(1, height, 0), (-3, height - 2, 1), (2, height - 3, 3), (-1, height - 4, -3)]
    for tip in tops:
        branch(site, (0, height - 6, 0), tip)
        crown(site, tip, 3, LEAVES, randomizer)
    for x, y, z in tops[1:]:
        site.put(x, y - 2, z, "hanging_roots")
        site.put(x - 1, y - 1, z, PETALS)
        site.put(x - 1, y - 2, z, "ochre_froglight")
        site.put(x - 1, y - 3, z, "medium_amethyst_bud[facing=down]")
    return site


def willow(name, height, seed):
    """湿地的柳树向两侧分叉，低垂的叶帘之间保留空隙"""
    site = Structure(name)
    generator = random.Random(seed)
    site.pillar(0, 0, 0, height - 3, WILLOW_BARK)
    for x, z in ((1, 0), (0, -1), (0, 1), (-1, 0)):
        site.put(x, 0, z, "mangrove_roots")
        branch(site, (0, height - 4, 0), (2 * x, height - 1, 2 * z))
    for x in range(-4, 5):
        for z in range(-4, 5):
            distance = x * x + z * z
            if distance > generator.randint(15, 22):
                continue
            top = height - distance // 10
            bottom = top - 1
            if distance >= 11:
                bottom = bottom - generator.choice([0, 0, 1, 2, 3])
            site.pillar(x, z, max(bottom, 2), top, LEAVES)
    return site


def vent(name, height):
    """石片向高处逐层收窄，中间留风孔，边缘由蓝色玻璃标出"""
    site = Structure(name)
    for x in range(-2, 3):
        rise = height - abs(x) * 2
        if x < 0:
            rise = rise - 2
        for y in range(rise):
            if x == 0 and y >= 2 and y < height - 4:
                continue
            stone = "tuff"
            if y > rise // 2:
                stone = "calcite"
            site.put(x, y, 0, stone)
        if abs(x) < 2:
            site.put(x, rise, 0, "light_blue_stained_glass")
        if abs(x) == 1:
            site.put(x, 0, -1, "andesite")
            site.put(x, 0, 1, "andesite")
    return site


def patch(pack, name, fallback, groups):
    """每簇落在实际地面上。纯数据包改种原版野花，不依赖附加模组的方块"""
    path = "vale/" + name
    state = {"id": "minecraft:" + fallback}
    if pack.addon:
        state = {"id": NAMESPACE + ":" + name, "properties": {"age": "2"}}
    pack.json("worldgen/feature/" + path, {"type": "minecraft:simple_block", "to_place": state})
    tests = [
        {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"},
        {"type": "minecraft:matching_blocks", "blocks": SOILS, "offset": [0, -1, 0]}
    ]
    spread = {"type": "minecraft:trapezoid", "min": -PATCH_RADIUS, "max": PATCH_RADIUS, "plateau": 0}
    placement = [
        {"type": "minecraft:count", "count": groups},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:count", "count": ATTEMPTS_PER_PATCH},
        {"type": "minecraft:offset", "x": spread, "y": 0, "z": spread},
        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
        {"type": "minecraft:biome"},
        {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": tests}}
    ]
    if pack.addon:
        placement.append({"type": NAMESPACE + ":outside_buildings"})
    pack.json("worldgen/placed_feature/" + path, {"feature": "sapphirelogic:" + path, "placement": placement})


def register(pack):
    """新地标植物与普通花草分别布置，树冠不会依赖采收方块"""
    arches = [twilight_tree("violet_arch", 11, 47), twilight_tree("twilight_arch", 14, 61)]
    willows = [willow("bank_willow", 8, 127), willow("fen_willow", 10, 103)]
    vents = [vent("stone_whistle", 9), vent("high_whistle", 12)]
    feature(pack, "twilight", arches, 3, 1)
    feature(pack, "willows", willows, 1, 2)
    feature(pack, "wind_flutes", vents, 2, 4)
    for plant, fallback, groups in PATCHES:
        patch(pack, plant, fallback, groups)
