"""谐振界独立的群系、光照和天然矿脉"""
from worldgen.botany import build_groves
from worldgen import frontiers
from worldgen.daylight import OverworldRules
from creatures.fauna import natural_spawns
from worldgen.relief import build_relief, WORLD_ID

ANY = [-2.0, 2.0]
LAND = [-0.14, 0.5]
SLOPE = [0.08, 0.5]
HIGH = [0.5, 2.0]
MILD = [-2.0, 0.12]
WARM = [0.12, 2.0]
# 低湿地随海拔向铜叶坡地过渡，高地按湿度分成迎风坡和背风坡
CANOPY = [-0.18, 0.12]
MARSH = [LAND[0], 0.22]
BANK = (WARM, [-0.08, 0.08], [LAND[0], SLOPE[0]], 0, 0)
REGION_NAMES = {
    "echo_vale": ("回声谷", "Echo Vale"),
    "gleam_fields": ("蓝晶草甸", "Sapphire Meadow"),
    "resonant_grove": ("苍翠森林", "Verdant Forest"),
    "verdigris_flats": ("铜锈荒原", "Verdigris Flats"),
    "copper_braids": ("铜叶坡地", "Copperleaf Slopes"),
    "chime_ridges": ("鸣石林", "Chiming Stone Forest"),
    "mirror_shoals": ("白莲浅滩", "White Lotus Shoals"),
    "silent_depths": ("静默洞穴", "Silent Caves"),
    "shattered_spires": ("碎晶峰", "Shattered Spires"),
    "memory_sea": ("寂海", "Still Sea"),
    "dusk_glade": ("暮铃林", "Dusk Bell Grove"),
    "amber_fen": ("琥珀苇泽", "Amber Fen"),
    "wind_terraces": ("风蚀台地", "Wind-Carved Terraces")
}
MEADOW = ["flower_plains", "patch_grass_plain", "patch_firefly_bush_near_water"]
MOSS = ["flower_forest_flowers", "patch_grass_forest", "patch_firefly_bush_near_water"]


class Region:
    """每个地区分别定义气候、草木水色以及地表点缀"""

    def __init__(self, name, climate, grass, leaf, water, plants, extra_climate=None):
        """保存该地区的气候参数和颜色"""
        self.name = name
        self.climates = [climate]
        if extra_climate is not None:
            self.climates.append(extra_climate)
        self.grass = grass
        self.leaf = leaf
        self.water = water
        self.plants = plants

    def position(self, climate):
        """同一片草地既能长在平原也能长在低岸，两种位置共用一份群系定义"""
        temperature, humidity, coast, depth, basin = climate
        return {
            "biome": "sapphirelogic:" + self.name,
            "parameters": {
                "temperature": temperature,
                "humidity": humidity,
                "continentalness": coast,
                "erosion": 0.0,
                "depth": depth,
                "weirdness": basin,
                "offset": 0.0
            }
        }

    def biome(self, minerals):
        """保留一致的矿物生成次序，避免跨群系出现循环依赖"""
        stages = []
        for step in range(11):
            stages.append([])
        stages[2].append("minecraft:amethyst_geode")
        stages[6] = minerals
        for plant in self.plants:
            key = plant
            if ":" not in plant:
                key = "minecraft:" + plant
            stages[9].append(key)
        carvers = ["minecraft:cave", "minecraft:canyon"]
        if self.name == "echo_vale":
            carvers = []
        return {
            "has_precipitation": False,
            "temperature": 0.65,
            "downfall": 0.4,
            "effects": {"water_color": self.water, "grass_color": self.grass, "foliage_color": self.leaf},
            "attributes": {"minecraft:visual/water_fog_color": self.water},
            "carvers": carvers,
            "features": stages
        }


# 依次是温度、湿度、海拔、地下深度、是否靠近回声谷
REGIONS = [
    Region("echo_vale", (ANY, ANY, ANY, 0, 1), "#65bda1", "#3b9998", "#249ebb", []),
    Region("gleam_fields", (MILD, [-2.0, 0.05], LAND, 0, 0), "#6fc794", "#439689", "#2475af",
           ["sapphirelogic:sparse", "sapphirelogic:needles"] + MEADOW, extra_climate=BANK),
    Region("resonant_grove", (CANOPY, [0.05, 2.0], LAND, 0, 0), "#439894", "#327f9b", "#27789b",
           ["sapphirelogic:bells", "sapphirelogic:needles"] + MOSS),
    Region("verdigris_flats", (WARM, [-2.0, -0.08], LAND, 0, 0), "#c59858", "#ca6e47", "#2f898c",
           ["sapphirelogic:sparse", "sapphirelogic:needles", "patch_grass_savanna"]),
    Region("copper_braids", (WARM, [-0.08, 0.08], SLOPE, 0, 0), "#cfa353", "#db602e", "#389e9d",
           ["sapphirelogic:umbrellas", "flower_plains", "patch_grass_savanna"],
           extra_climate=(WARM, [0.08, 2.0], [MARSH[1], SLOPE[1]], 0, 0)),
    Region("chime_ridges", ([-2.0, 0.08], [-0.08, 2.0], HIGH, 0, 0), "#759c91", "#728cc8", "#5779be",
           ["sapphirelogic:forks", "sapphirelogic:needles", "flower_meadow", "patch_grass_meadow"]),
    Region("mirror_shoals", (ANY, ANY, [-0.63, -0.14], 0, 0), "#79c6af", "#69a8be", "#2cacc6",
           ["sapphirelogic:water_bloom", "seagrass_normal"]),
    Region("silent_depths", (ANY, ANY, ANY, 1, ANY), "#344c64", "#314963", "#264475", ["glow_lichen"]),
    Region("shattered_spires", ([0.08, 2.0], ANY, HIGH, 0, 0), "#668eab", "#6e8bc5", "#4468ae",
           ["sapphirelogic:needles", "trees_snowy", "patch_grass_meadow"]),
    Region("memory_sea", (ANY, ANY, [-2.0, -0.63], 0, 0), "#3baca6", "#368883", "#204f98",
           ["seagrass_normal", "kelp_cold"]),
    Region("dusk_glade", ([-2.0, CANOPY[0]], [0.05, 2.0], LAND, 0, 0), "#679e93", "#8966ad", "#4179b8",
           ["sapphirelogic:twilight", "sapphirelogic:dusk_bell"] + MOSS),
    Region("amber_fen", (WARM, [0.08, 2.0], MARSH, 0, 0), "#a9b565", "#669050", "#419b94",
           ["sapphirelogic:willows", "sapphirelogic:amber_reed", "sapphirelogic:water_bloom"] + MEADOW),
    Region("wind_terraces", ([-2.0, 0.08], [-2.0, -0.08], HIGH, 0, 0), "#72adac", "#5986a5", "#4982c0",
           ["sapphirelogic:wind_flutes", "sapphirelogic:windplume", "flower_meadow", "patch_grass_meadow"])
]


def build_terrain(pack):
    """独立昼夜沿用原版的日月与睡眠规则，地形仍由回声谷生成器绘制"""
    build_relief(pack)
    build_groves(pack)
    frontiers.register(pack)
    rules = OverworldRules()
    rules.write(pack)
    choices = []
    for region in REGIONS:
        for climate in region.climates:
            choices.append(region.position(climate))
        if pack.addon:
            chinese, english = REGION_NAMES[region.name]
            pack.addon.text("biome.sapphirelogic." + region.name, chinese, english)
        minerals = rules.minerals(region.name, pack.with_logic)
        biome = region.biome(minerals)
        rules.climate(region.name, biome)
        natural_spawns(region.name, pack.species, biome["attributes"])
        pack.json("worldgen/biome/" + region.name, biome)
    source = {"type": "minecraft:multi_noise", "biomes": choices}
    generator = {"type": "minecraft:noise", "settings": WORLD_ID, "biome_source": source}
    pack.json("dimension/resonance", {"type": WORLD_ID, "generator": generator})
