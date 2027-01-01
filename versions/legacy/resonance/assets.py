"""将共用谐振界资源转换成对应游戏的独立数据包内容"""
import json
import sys
from zipfile import ZipFile

import commands
import court
import land
import inventory
import materials
import supplies
import templates
from prepare import PROJECT, Target

SOURCE = PROJECT / "build/resonance/Resonance-Resources.zip"
PLURAL = {"structure": "structures", "loot_table": "loot_tables", "recipe": "recipes",
          "advancement": "advancements", "predicate": "predicates", "function": "functions"}


class Resources(Target):
    """安装包和开发用资源读取同一份原始清单"""

    def __init__(self, version, release, energy):
        """资源只写入该版本自己的构建目录"""
        super().__init__(version)
        self.folder = self.output.parent / "resources"
        self.materials = materials.replacements(self)
        self.release = release
        self.energy = energy
        self.protected = []
        self.chests = {}
        self.paths = set()

    def build(self):
        """先转换生成器输出的模板和物品，再写入补充标签"""
        with ZipFile(SOURCE) as archive:
            self.entries = set(archive.namelist())
            # 这两座建筑的普通箱和铜箱共同参与抽样，转换前先记录原来的区别
            for site in ("echo_village", "tide_station"):
                model = archive.read("data/sapphirelogic/structure/" + site + ".nbt")
                self.chests[site] = templates.chest_directions(model, self.materials)
            self.surface = json.loads(archive.read("data/sapphirelogic/worldgen/material_rule/resonance.json"))
            for path in archive.namelist():
                if path == court.BUILD:
                    court.stages(archive, self)
                elif path.startswith("assets/") and "/items/" in path and path.endswith(".json"):
                    self.backpack(archive, path)
                elif self.keep(path):
                    self.write(path, archive.read(path))
        if self.classic:
            rule = {"condition": "minecraft:location_check", "predicate": {"dimension": "sapphirelogic:resonance"}}
            self.write_json("data/sapphirelogic/predicate/inside_resonance.json", rule)
        if not self.protected:
            raise ValueError("缺少建筑保护清单")
        tag = {"replace": False, "values": self.protected}
        self.write_json("data/sapphirelogic/tags/block/vale/preserve.json", tag)
        for path in self.folder.rglob("*"):
            if path.is_file() and path not in self.paths:
                path.unlink()
        print("Resonance resources", self.version, len(self.paths))

    def backpack(self, archive, path):
        """方块本体可以直接充当背包模型，旧版需要建立单独的父模型引用"""
        item = path.replace("/items/", "/models/item/")
        if item in self.entries:
            return
        model = json.loads(archive.read(path))["model"]
        if model.get("type") != "minecraft:model":
            raise ValueError("需要适配的背包模型 " + path)
        namespace, location = model["model"].split(":")
        parent = "assets/" + namespace + "/models/" + location + ".json"
        if parent not in self.entries:
            raise ValueError("找不到方块模型 " + parent)
        self.write_json(item, {"parent": model["model"]})

    def keep(self, name):
        """旧版没有悬挂物品定义、时间轴和独立表面规则目录"""
        if name.endswith("/function/resonance/start_clock.mcfunction"):
            return False
        for folder in ("/items/", "/timeline/", "/world_clock/", "/worldgen/material_rule/", "/tags/loot_table/"):
            if folder in name:
                return False
        # 交给 Fabric 分别提供资源包和数据包版本，旧版的两个格式编号不同
        return name != "pack.mcmeta" and not name.endswith("/")

    def path(self, name):
        """旧版的顶层目录用复数，worldgen 内的类型名称仍是单数"""
        name = name.replace("/worldgen/feature/", "/worldgen/configured_feature/")
        if self.caves:
            name = name.replace("/worldgen/structure/", "/worldgen/configured_structure_feature/")
        if not self.java17 or not name.startswith("data/"):
            return self.folder / name
        parts = name.split("/")
        parts[2] = PLURAL.get(parts[2], parts[2])
        if parts[2] == "tags" and parts[3] in ("block", "item", "entity_type", "fluid", "function"):
            parts[3] = parts[3] + "s"
        return self.folder / "/".join(parts)

    def write(self, name, content):
        """每种资源独立转换，不改动原始的 26.4 文件"""
        if name.endswith(".nbt"):
            content = templates.convert(content, self)
        elif name.endswith(".mcfunction"):
            if name == court.WAIT:
                content = court.retry(content)
            content = commands.convert(name, content, self)
        elif name.endswith((".json", ".mcmeta")):
            document = self.document(name, json.loads(content))
            self.write_json(name, document)
            return
        self.save(name, content)

    def document(self, name, data):
        """附加模组使用目标版自己的运行环境和注册表"""
        if name == "fabric.mod.json":
            return self.metadata(data)
        if name == "sapphirelogic.challenges.json":
            data["mixins"].remove("OldTemplateMixin")
            data["mixins"].remove("OldFunctionMixin")
            data["mixins"].append("TemplateAccess")
            data["mixins"].append("ValleyTimeMixin")
            if self.version == "1.19.2":
                data["mixins"].append("DimensionSettings")
            if self.java17 and not self.early:
                data["mixins"].append("ClockHandAccess")
        if name == "sapphirelogic.guardian_bars.json":
            data["client"].append("WheelFaces")
            if self.caves:
                data["client"].append("ExtensiblePartMixin")
        if name in ("sapphirelogic.challenges.json", "sapphirelogic.guardian_bars.json"):
            data["compatibilityLevel"] = "JAVA_21"
            if self.java17:
                data["compatibilityLevel"] = "JAVA_17"
        if "/models/block/works/" in name:
            return inventory.machine(data)
        if "/tags/" in name:
            if name == "data/minecraft/tags/function/load.json":
                data["values"].remove("sapphirelogic:resonance/start_clock")
            if self.classic and "minecraft:cherry_grove" in data["values"]:
                data["values"].remove("minecraft:cherry_grove")
        elif "/recipe/" in name:
            return supplies.recipe(data, self)
        elif "/advancement/" in name:
            return supplies.advancement(data, self)
        elif "/loot_table/" in name:
            return supplies.loot(data, self)
        elif "/predicate/" in name:
            return supplies.condition(data)
        return land.convert(name, data, self)

    def metadata(self, data):
        """只保留目标游戏能执行的入口，能源接口打包在同一个附加模块中"""
        data["version"] = self.release + "+" + self.version
        data["depends"]["minecraft"] = self.version
        data["depends"]["java"] = ">=21"
        if self.java17:
            data["depends"]["java"] = ">=17"
        data["depends"]["sapphirelogic"] = ">=" + self.release
        data["depends"]["team_reborn_energy"] = ">=" + self.energy
        # 原始的能源库已经过官方映射，直接随附加模组一起装入
        library = "META-INF/jars/energy-" + self.energy + ".jar"
        data["jars"] = [{"file": library}]
        for group, items in data["entrypoints"].items():
            active = []
            for entry in items:
                if "OldGuides::" not in entry and entry not in active:
                    active.append(entry)
            data["entrypoints"][group] = active
        data["entrypoints"]["main"].append("dev.sapphirelogic.resonance.tools.travel.ValleyClock")
        data["entrypoints"]["client"].append("dev.sapphirelogic.resonance.tools.travel.ValleySky")
        if self.version == "1.19.2":
            data["entrypoints"]["main"].append("dev.sapphirelogic.resonance.tools.worldgen.ValleyDimension")
        data["entrypoints"]["main"].append("dev.sapphirelogic.resonance.tools.worldgen.PlaceTemplate")
        if self.caves:
            data["accessWidener"] = "sapphirelogic.caves.accesswidener"
        if self.early:
            tools = "dev.sapphirelogic.resonance.tools."
            data["entrypoints"]["main"].append(tools + "combat.ClockHand::register")
            data["entrypoints"]["client"].append(tools + "model.ClockHandRenderer::register")
        return data

    def write_json(self, name, data):
        """只转换数据中的完整物品名，避免更改语言文件中的普通文本"""
        content = json.dumps(data, ensure_ascii=False, indent=2)
        if name.startswith("data/"):
            for old, replacement in self.materials.items():
                content = content.replace('"' + old + '"', '"' + replacement + '"')
        self.save(name, (content + "\n").encode("utf-8"))

    def save(self, name, content):
        """同名资源不能重复写入，重新构建时复用未变化的结果"""
        path = self.path(name)
        if path in self.paths or not path.resolve().is_relative_to(self.folder.resolve()):
            raise ValueError("资源路径重复或越界 " + name)
        self.paths.add(path)
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.exists() or path.read_bytes() != content:
            path.write_bytes(content)


if __name__ == "__main__":
    Resources(sys.argv[1], sys.argv[2], sys.argv[3]).build()
