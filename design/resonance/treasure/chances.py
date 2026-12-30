"""决定一个位置是否放补给箱，箱内物品仍由各地的战利品表决定"""
import json

from pipeline.arrival import PREFIX, function
from pipeline.structure import Structure
from treasure.pools import NAMESPACE, ROOT
from worldgen.relief import WORLD_ID

# 每个位置各抽一次，数值表示平均多少处能遇见一个箱子
ROAD = 3
ISLAND = 5
SUPPLIES = {
    "lodge": (ROAD, "spruce_planks"),
    "tower": (ROAD, "spruce_planks"),
    "mill_annex": (ROAD, "spruce_planks"),
    "net_house": (ROAD, "spruce_planks"),
    "grain_house": (ROAD, "spruce_planks"),
    "dye_house": (ROAD, "spruce_planks"),
    "outcrop": (ROAD, "smooth_basalt"),
    "waystation": (ROAD, "spruce_planks"),
    "wind_lookout": (ROAD, "polished_tuff"),
    "needle": (ISLAND, "dark_prismarine"),
    "willow": (ISLAND, "dark_prismarine"),
    "south_bridge": (ISLAND, "dark_prismarine"),
    "east_bridge": (ISLAND, "dark_prismarine"),
    "west_bridge": (ISLAND, "dark_prismarine"),
    "sky_dock": (ISLAND, "spruce_planks"),
    "prism_arch": (ISLAND, "smooth_quartz"),
    "relay": (ISLAND, "polished_tuff"),
    "archive": (ISLAND, "bookshelf"),
    "observatory": (ISLAND, "polished_blackstone"),
    "tide_gate": (ISLAND, "polished_blackstone")
}


def supply(area, metadata):
    """完整潮汐站留一份修线材料和一本读窗手记，独立小岛仍按普通补给抽取"""
    path = metadata.get("LootTable", "")
    if not path.startswith(NAMESPACE + ROOT):
        return None
    name = path.removeprefix(NAMESPACE + ROOT)
    if area == "tide_station" and name in ("relay", "archive"):
        return None
    return SUPPLIES.get(name)


def processors(pack, site):
    """自然生成时由原版结构处理器按世界坐标抽取，同一箱位跨区块加载时结果一致"""
    materials = {}
    for point, metadata in site.block_entities.items():
        if "LootTable" not in metadata:
            continue
        block = site.blocks[point].partition("[")[0]
        choice = supply(site.name, metadata)
        # 原版规则只能识别方块。整座建筑中同一种箱子必须遵守相同的生成规则
        if block in materials and materials[block] != choice:
            raise ValueError("同一模板中的箱子材质冲突 " + site.name + " " + block)
        materials[block] = choice

    rules = []
    for block, choice in materials.items():
        if choice is None:
            continue
        interval, filling = choice
        # 规则命中时换回木柜或石板，同时清掉原有箱子的名字和战利品表
        match = {
            "predicate_type": "minecraft:random_block_match",
            "block": "minecraft:" + block,
            "probability": 1 - 1 / interval
        }
        rules.append({
            "input_predicate": match,
            "location_predicate": {"predicate_type": "minecraft:always_true"},
            "output_state": "minecraft:" + filling,
            "block_entity_modifier": {"type": "minecraft:clear"}
        })
    if not rules:
        return "minecraft:empty"
    name = "supplies/" + site.name
    processor = {"processor_type": "minecraft:rule", "rules": rules}
    pack.json("worldgen/processor_list/" + name, {"processors": [processor]})
    return NAMESPACE + name


class FirstVisit:
    """固定入口用放置指令，不经过拼图处理器，先建柜架，再独立抽取每个箱位"""

    def __init__(self, pack, area):
        """保存建造区域，用它已有的存档标记保护重访时的建筑"""
        self.pack = pack
        self.area = area
        self.commands = []

    def prepare(self, site, origin):
        """只在需要替换箱子时复制模板，留下原图供野外自然生成使用"""
        fixed = site
        for point, metadata in site.block_entities.items():
            chance = supply(self.area, metadata)
            if chance is None:
                continue
            if fixed is site:
                fixed = Structure(site.name)
                fixed.blocks = site.blocks.copy()
                fixed.block_entities = site.block_entities.copy()
                fixed.occupants = site.occupants.copy()
            interval, filling = chance
            del fixed.block_entities[point]
            fixed.blocks[point] = filling
            self.place(site, point, origin, interval, filling)
        return fixed

    def place(self, site, point, origin, interval, filling):
        """在首次建造时只替换配套的填充方块，不改动其他容器和玩家的物品"""
        predicate = "supplies/one_in_" + str(interval)
        chance = {"type": "minecraft:random_chance", "chance": 1 / interval}
        self.pack.json("predicate/" + predicate, chance)
        x = point[0] + origin[0]
        y = point[1] + origin[1]
        z = point[2] + origin[2]
        position = f"{x} {y} {z}"
        metadata = json.dumps(site.block_entities[point], ensure_ascii=False, separators=(",", ":"))
        box = "minecraft:" + site.blocks[point] + metadata
        test = f"execute if block {position} minecraft:{filling} if predicate {NAMESPACE}{predicate}"
        self.commands.append(test + f" run setblock {position} {box}")

    def finish(self, commands):
        """沿用旧版的补给标记，抽到空位也算建造成功，进出维度不会再抽"""
        storage = NAMESPACE + self.area
        lines = [
            "execute unless dimension " + WORLD_ID + " run return fail",
            "execute if data storage " + storage + " ready run return 1",
            "execute if data storage " + storage + " chests_v1 run return 1"
        ]
        lines.extend(self.commands)
        lines.append("data modify storage " + storage + " chests_v1 set value 1b")
        lines.append("return 1")
        name = "treasure/first_" + self.area
        function(self.pack, name, lines)
        commands.append("function " + PREFIX + name)
