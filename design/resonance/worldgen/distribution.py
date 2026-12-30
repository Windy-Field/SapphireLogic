"""按实际占地划分选址组。同组建筑共享候选区块，一处只建一座"""
from pipeline.manifest import NAMESPACE
from worldgen.relief import SEA_LEVEL

ROOT = "sapphirelogic:ruins/"
VILLAGE = "echo_village"
SKYLINE = "high_islands"
ISLETS = "low_islands"
ROADS = "countryside"
PROTECTED = "arrival"


class RegionGrid:
    """用原版随机散布规则布点，间距和互斥范围的单位都是区块"""

    def __init__(self, name, spacing, separation, salt):
        """分配独立的种子盐，让各层不会总是垂直对齐"""
        self.name = name
        self.placement = {
            "type": "minecraft:random_spread",
            "spacing": spacing,
            "separation": separation,
            "salt": salt
        }
        self.entries = []

    def avoid(self, other, radius):
        """宁可少一处小地标，也给大建筑和接入山坡的地基留足空间"""
        self.placement["exclusion_zone"] = {"other_set": ROOT + other, "chunk_count": radius}

    def include(self, name, weight):
        """同组只抽取一个符合群系和地形要求的建筑"""
        self.entries.append({"structure": ROOT + name, "weight": weight})

    def write(self, pack):
        """不带空中站的原版预览不输出空的岛屿组"""
        if self.entries:
            pack.json("worldgen/structure_set/ruins/" + self.name, {
                "placement": self.placement,
                "structures": self.entries
            })


class Sites:
    """集中安排区块间距，独立建筑只需声明自己的类型、权重和高度"""

    def __init__(self):
        """地面保留农田缓坡，高空为整座演算庭和三座跨岛桥留出空间"""
        self.villages = RegionGrid(VILLAGE, 24, 11, 713070)
        self.roads = RegionGrid(ROADS, 7, 3, 713061)
        self.roads.avoid(VILLAGE, 7)
        self.islets = RegionGrid(ISLETS, 5, 3, 713051)
        self.skyline = RegionGrid(SKYLINE, 48, 16, 713074)
        self.sanctums = RegionGrid("resonance_sanctum", 10, 4, 713087)

    def export(self, pack):
        """附加模组按实际坐标保护教学区，纯数据包用维度原点作为禁入区"""
        if pack.addon:
            # 大岛最远伸出 58 格，村屋和农田也要避开它在地面的阴影
            self.villages.avoid(SKYLINE, 8)
            self.islets.avoid(VILLAGE, 5)
            self.sanctums.placement["exclusion_zone"] = {"other_set": "minecraft:villages", "chunk_count": 4}
            self.sanctums.write(pack)
            pack.addon.main.append("dev.sapphirelogic.resonance.content.worldgen.ExpeditionSites")
        else:
            pack.json("worldgen/structure_set/ruins/" + PROTECTED, {
                "placement": {"type": "minecraft:dimension_origin"}, "structures": []
            })
            self.villages.avoid(PROTECTED, 16)
            self.skyline.avoid(PROTECTED, 16)
            self.roads.placement["separation"] = 5
        for grid in (self.villages, self.roads, self.islets, self.skyline):
            grid.write(pack)


class Plot:
    """地形约束与原版模板的地坪位置共用同一个原点"""

    def __init__(self, layer, minimum, maximum, relief=0, margin=0, base=0, clearance=144):
        """高度和高差以格为单位。base 是模板中与野外地面齐平的那层"""
        if minimum > maximum:
            raise ValueError("建筑最低海拔不能超过最高海拔")
        self.rules = {
            "layer": layer,
            "minimum": minimum,
            "maximum": maximum,
            "relief": relief,
            "margin": margin
        }
        self.base = base
        self.clearance = clearance

    def apply(self, pack, entry, corner, extent):
        """附加模组保留原版拼图的旋转与存档，仅在选址时多做地形检查"""
        bottom = corner[1] - self.base
        if pack.addon:
            entry["type"] = NAMESPACE + ":landmark"
            entry["corner"] = [corner[0], bottom, corner[2]]
            entry["plot"] = self.rules
            entry["clearance"] = self.clearance
            return
        self.preview(entry, bottom, extent)

    def preview(self, entry, bottom, extent):
        """单独加载预览数据包时，只使用游戏内置的拼图和地形适配器"""
        entry["type"] = "minecraft:jigsaw"
        entry["size"] = 1
        # 拼图按中心向外计距离，整座双层演算庭的边长可大于单侧距离上限
        entry["max_distance_from_center"] = min(128, extent)
        entry["use_expansion_hack"] = False
        if self.rules["layer"] == "land":
            entry["start_height"] = {"absolute": bottom}
            entry["project_start_to_heightmap"] = "WORLD_SURFACE_WG"
            entry["terrain_adaptation"] = "beard_box"
            return
        if self.rules["layer"] == "water":
            entry["start_height"] = {"absolute": SEA_LEVEL + bottom + 1}
            return
        entry["start_height"] = {
            "type": "minecraft:uniform",
            "min_inclusive": {"absolute": self.rules["minimum"] + bottom + 1},
            "max_inclusive": {"absolute": self.rules["maximum"] + bottom + 1}
        }
