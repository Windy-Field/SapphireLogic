"""核对转换后的谐振界安装模块，特别检查服务端无法发现的背包模型和入口"""
import re
from archive_checks import read_json, require

NAMESPACE = "sapphirelogic_resonance"
ASSETS = "assets/" + NAMESPACE + "/"
MODULES = "META-INF/services/dev.sapphirelogic.resonance.tools.content."
ANGLES = (-45, -22.5, 0, 22.5, 45)
ARENAS = ("clock_court", "induction_forge", "last_station")


def check_models(addon, files):
    """每个有物品形态的方块必须能解析到自己的模型，技术方块不应出现在背包里"""
    states = ASSETS + "blockstates/"
    for path in files:
        if not path.startswith(states) or not path.endswith(".json"):
            continue
        name = path.removeprefix(states)
        if name == "gate_panel.json":
            continue
        item = read_json(addon, ASSETS + "models/item/" + name)
        parent = item.get("parent", "")
        if parent.startswith(NAMESPACE + ":"):
            model = ASSETS + "models/" + parent.split(":")[1] + ".json"
            require(model in files, "背包模型没有对应的父模型 " + model)
    for path in files:
        if not path.startswith(ASSETS + "models/block/works/") or not path.endswith(".json"):
            continue
        for box in read_json(addon, path).get("elements", []):
            angle = box.get("rotation", {}).get("angle", 0)
            require(angle in ANGLES, "旧版不支持此旋转角度 " + path + " " + str(angle))


def check_versions(addon, inner, files, game):
    """确认玩家拿到的是目标游戏的运行时类，旧版不依赖 Java 21 或开发映射"""
    target = 17
    if game == "1.21.1":
        target = 21
    require(inner["depends"]["java"] == ">=" + str(target), "内部模组声明的 Java 版本错误")
    for name in files:
        require(not name.startswith("dev/sapphirelogic/resonance/check/"), "谐振界误装了测试入口 " + name)
        if name.endswith(".class"):
            data = addon.read(name)
            major = int.from_bytes(data[6:8], "big")
            require(major <= target + 44, "类文件超过本版 Java 运行环境 " + name)
    listener = addon.read("dev/sapphirelogic/resonance/content/creature/Listener.class")
    require(b"net/minecraft/class_" in listener, "报务员仍然使用开发环境类名")
    if game == "1.18.2":
        access = addon.read(inner["accessWidener"])
        require(access.splitlines()[0].split()[-1] == b"intermediary", "水轮访问规则未转换成游戏运行时名称")
    if game in ("1.19.2", "1.18.2"):
        require("dev/sapphirelogic/resonance/tools/combat/ClockHand.class" in files, "旧版缺少实体钟针")


def check_court(addon, files, suffix):
    """按执行顺序核对演算庭分批建造的模板，不能漏装、重复或提前写入完成标记"""
    folder = "data/sapphirelogic/function" + suffix + "/resonance/tide_computer/"
    templates = "data/sapphirelogic/structure" + suffix + "/computer/"
    source = addon.read(folder + "build.mcfunction").decode("utf-8")
    batches = re.findall(r"function sapphirelogic:resonance/tide_computer/(install_\d+)", source)
    require(len(batches) > 1, "旧版演算庭没有分批生成")
    resume = addon.read(folder + "resume.mcfunction").decode("utf-8")
    require("sl_cpu_visit" in resume and "tide_computer/poll" in resume, "演算庭续建缺少玩家和区块检查")
    expected = set()
    for file in files:
        if file.startswith(templates) and file.endswith(".nbt"):
            expected.add(file)
    placed = set()
    for name in batches:
        part = addon.read(folder + name + ".mcfunction").decode("utf-8")
        pieces = re.findall(r"place template sapphirelogic:computer/(part_\d+)", part)
        require(pieces, "空的演算庭建造步骤 " + name)
        for piece in pieces:
            require(piece == "part_" + str(len(placed)), "错误的演算庭安装顺序 " + piece)
            placed.add(templates + piece + ".nbt")
        last = name == batches[-1]
        require(("ready set value 1b" in part) == last, "演算庭完成标记顺序错误 " + name)
        require(("tide_computer/resume 1t replace" in part) != last, "演算庭续建步骤错误 " + name)
    require(placed == expected, "演算庭安装步骤与模板清单不一致")


def check_crates(addon):
    """旧版几种铜箱共用一种外观。只允许模板中的随机箱参与替换，固定箱必须保留"""
    expected = {
        "echo_village": {"south": "minecraft:spruce_planks"},
        "tide_station": {"south": "minecraft:dark_prismarine", "north": "minecraft:polished_blackstone",
                         "west": "minecraft:polished_blackstone"}
    }
    root = "data/sapphirelogic/worldgen/processor_list/supplies/"
    for site, allowed in expected.items():
        data = read_json(addon, root + site + ".json")
        found = {}
        for processor in data["processors"]:
            for rule in processor.get("rules", []):
                test = rule["input_predicate"]
                require(test["predicate_type"] == "minecraft:random_blockstate_match", "补给箱缺少状态检查 " + site)
                state = test["block_state"]
                facing = state["Properties"]["facing"]
                require(state["Name"] == "minecraft:chest", "旧版没有这种补给箱 " + site)
                require(facing not in found, "同一个补给箱重复抽取 " + site)
                found[facing] = rule["output_state"]["Name"]
        require(found == allowed, "随机补给与保底箱的范围冲突 " + site)


def check_legacy(addon, inner, game, suffix):
    """检查模型、进入世界的模块、自然结构和模板保护条件"""
    files = set(addon.namelist())
    require(inner["depends"]["minecraft"] == game, "谐振界与电路包游戏版本不一致")
    check_versions(addon, inner, files, game)
    check_models(addon, files)
    check_court(addon, files, suffix)
    check_crates(addon)
    for group in ("main", "client"):
        entries = inner["entrypoints"][group]
        require(len(entries) == len(set(entries)), "重复的模组入口 " + group)
        for entry in entries:
            path = entry.split("::")[0].replace(".", "/") + ".class"
            require(path in files, "找不到模组入口 " + entry)
    for index in ("ValleyModule", "ValleyMaterials"):
        entries = addon.read(MODULES + index).decode("utf-8").splitlines()
        require(entries, "空的谐振界服务清单 " + index)
        for name in entries:
            require(name.replace(".", "/") + ".class" in files, "缺少谐振界服务 " + name)
    folder = "data/sapphirelogic/worldgen/"
    kind = "structure/"
    if game == "1.18.2":
        kind = "configured_structure_feature/"
    for name in ARENAS:
        site = read_json(addon, folder + kind + name + ".json")
        require(site["type"] == NAMESPACE + ":landmark", "场地未使用自然建筑登记 " + name)
        if game == "1.18.2":
            site = site["config"]
        pool = site["start_pool"].split(":")[1]
        pieces = read_json(addon, folder + "template_pool/" + pool + ".json")
        require(pieces["elements"], "缺少守卫场地模板 " + pool)


def check_energy(library, inner):
    """外部没有安装能源模组时，包内自带的版本也必须满足附加模块要求"""
    info = read_json(library, "fabric.mod.json")
    require(info["id"] == "team_reborn_energy", "缺少能源接口")
    require("team/reborn/energy/api/EnergyStorage.class" in library.namelist(), "能源接口没有存储类")
    version = inner["depends"]["team_reborn_energy"]
    require(version == ">=" + info["version"], "内嵌的能源接口版本与声明不同")
