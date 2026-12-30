"""读取当前游戏版本的原版规则，用谐振界自己的时钟驱动天空和作息"""
import json
from copy import deepcopy
import os
from pathlib import Path
from zipfile import ZipFile

from pipeline.arrival import function
from pipeline.project import MINECRAFT
from worldgen.relief import WORLD_ID

TIMELINES = ("day", "moon", "villager_schedule", "early_game")
CLOCK_RATE = 2

HABITATS = {
    "resonant_grove": "forest",
    "mirror_shoals": "river",
    "memory_sea": "ocean",
    "silent_depths": "dripstone_caves",
    "chime_ridges": "meadow",
    "shattered_spires": "stony_peaks",
    "verdigris_flats": "savanna",
    "copper_braids": "meadow",
    "dusk_glade": "flower_forest",
    "amber_fen": "swamp",
    "wind_terraces": "windswept_hills"
}


def installation():
    """和本项目使用同一份 Loom 缓存，只读取本地世界生成配置"""
    home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
    cache = home / "caches/fabric-loom" / MINECRAFT
    for filename in ("minecraft-client.jar", "minecraft-common.jar", "minecraft-extracted_server.jar"):
        jar = cache / filename
        if jar.is_file():
            return jar
    raise FileNotFoundError("请先在项目根目录运行 gradlew classes 以准备本地游戏资源")


class OverworldRules:
    """保留原版时间标记、睡眠规则和群系刷怪表，不修改主世界注册项"""

    def __init__(self):
        """构建时只读取本维度用到的几种群系和规则"""
        self.biomes = {}
        self.timelines = {}
        with ZipFile(installation()) as game:
            self.dimension = read(game, "dimension_type/overworld")
            for name in TIMELINES:
                self.timelines[name] = read(game, "timeline/" + name)
            for name in sorted(set(HABITATS.values()).union({"plains"})):
                self.biomes[name] = read(game, "worldgen/biome/" + name)

    def write(self, pack):
        """让谐振界的日月和村民读取独立时钟，保留原版睡醒时刻"""
        pack.json("world_clock/resonance", {})
        references = []
        for name, schedule in self.timelines.items():
            schedule["clock"] = WORLD_ID
            path = "resonance/" + name
            pack.json("timeline/" + path, schedule)
            references.append("sapphirelogic:" + path)
        settings = self.dimension
        settings["default_clock"] = WORLD_ID
        settings["timelines"] = references
        pack.json("dimension_type/resonance", settings)
        # 只在首次安装时设定倍速。读档后沿用原版保存的时钟、暂停和管理员设置
        setup = [
            "execute if data storage sapphirelogic:resonance clock_started run return fail",
            f"time of {WORLD_ID} rate {CLOCK_RATE}",
            "data modify storage sapphirelogic:resonance clock_started set value 1b"
        ]
        function(pack, "start_clock", setup, on_load=True)

    def climate(self, region, biome):
        """沿用相近原版群系的降水、生物类别与基础光照，保留谷地草木水色"""
        source = self.biomes[HABITATS.get(region, "plains")]
        for key in ("has_precipitation", "temperature", "downfall"):
            biome[key] = source[key]
        for key, value in source["attributes"].items():
            if key not in biome["attributes"]:
                biome["attributes"][key] = deepcopy(value)

    def minerals(self, region, with_logic):
        """保持原版地下装饰的顺序，先放完整矿层，再加蓝晶矿石两条分布带"""
        reference = self.biomes[HABITATS.get(region, "plains")]
        features = list(reference["features"][6])
        if with_logic:
            features.extend(["sapphirelogic:ore_sapphire", "sapphirelogic:ore_sapphire_lower"])
        return features


def read(game, path):
    """只处理数据包中的 JSON，不拷贝游戏客户端与素材"""
    return json.loads(game.read("data/minecraft/" + path + ".json"))
