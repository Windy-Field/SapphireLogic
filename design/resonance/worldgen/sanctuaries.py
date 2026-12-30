"""主世界地表的共鸣遗迹。两种残垣布局只有外观不同，修复步骤相同"""
from buildings.sanctum import ruin
from buildings.storage import recess
from treasure.sanctum import RELIQUARY
from worldgen.distribution import Plot
from worldgen.landmarks import register_structure

NAME = "resonance_sanctum"
BIOMES = ["plains", "sunflower_plains", "meadow", "flower_forest", "cherry_grove",
          "forest", "birch_forest", "old_growth_birch_forest", "taiga", "savanna",
          "old_growth_pine_taiga", "old_growth_spruce_taiga", "sparse_jungle", "savanna_plateau"]


def models():
    """两个模板都要保留能正常打开的铜箱和四个空接入位"""
    first = ruin(NAME, 216)
    second = ruin(NAME + "_weathered", 437)
    for site in (first, second):
        recess(site, RELIQUARY)
    return first, second


def register(pack):
    """这组地标只随组合版装入主世界，不改变原版建筑的生成表"""
    first, second = models()
    regions = []
    for biome in BIOMES:
        regions.append("minecraft:" + biome)
    pack.json("tags/worldgen/biome/has_structure/" + NAME, {"replace": False, "values": regions})
    tag = "#sapphirelogic:has_structure/" + NAME
    terrain = Plot("land", 63, 108, relief=5, margin=4, clearance=128)
    register_structure(pack, first, pack.sites.sanctums, terrain, biomes=tag,
                       dimension="minecraft:overworld", variations=(second,))
    RELIQUARY.write(pack)
