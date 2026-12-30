"""核对独立预览和模组中的箱位抽取规则"""
import json

from pipeline.validation import ROOT, check_member
from treasure.rewards import FRESH, PATINA, VERDIGRIS, WEATHERED
from worldgen.distribution import ISLETS


def check_supplies(archive, logic):
    """每种普通村屋都能抽到补给，磨坊手记和石桥下的归谷针必须保留"""
    village = {"chest": "spruce_planks", PATINA: "spruce_planks", WEATHERED: "spruce_planks"}
    check_processor(archive, "echo_village", 3, village)
    check_processor(archive, "waystation", 3, {WEATHERED: "spruce_planks"})
    check_processor(archive, "wind_lookout", 3, {WEATHERED: "polished_tuff"})
    check_first_visit(archive, "echo_vale", 3, 6)
    if not logic:
        return
    check_processor(archive, "outcrop", 3, {WEATHERED: "smooth_basalt"})
    islands = {
        "sky_dock": (WEATHERED, "spruce_planks"),
        "prism_arch": (WEATHERED, "smooth_quartz"),
        "needle": (WEATHERED, "dark_prismarine"),
        "willow": (WEATHERED, "dark_prismarine"),
        "relay": (FRESH, "polished_tuff"),
        "archive": (VERDIGRIS, "bookshelf"),
        "observatory": (PATINA, "polished_blackstone")
    }
    for name, pair in islands.items():
        block, filling = pair
        check_member(archive, ISLETS, name)
        check_processor(archive, name, 5, {block: filling})
    for original, variant in (("needle", "needle_crescent"), ("willow", "willow_bloom")):
        pool = ROOT + "worldgen/template_pool/ruins/" + original + ".json"
        options = json.loads(archive.read(pool))["elements"]
        if len(options) != 2 or options[0]["weight"] != options[1]["weight"]:
            raise ValueError("两种浮岛外观应各占一半 " + original)
        check_processor(archive, original, 5, {WEATHERED: "dark_prismarine"}, 1, variant)
    station = {PATINA: "polished_blackstone", WEATHERED: "dark_prismarine"}
    check_processor(archive, "tide_station", 5, station)
    check_first_visit(archive, "tide_station", 5, 10)


def check_processor(archive, name, interval, expected, index=0, variant=None):
    """读取拼图真正引用的处理器，避免碰到必需箱子或留下原箱的附加数据"""
    base = ROOT + "worldgen/"
    pool = json.loads(archive.read(base + "template_pool/ruins/" + name + ".json"))
    element = pool["elements"][index]["element"]
    if variant:
        name = variant
    if element["location"] != "sapphirelogic:ruins/" + name:
        raise ValueError("浮岛模板引用有误 " + name)
    if element["processors"] != "sapphirelogic:supplies/" + name:
        raise ValueError("结构没有引用补给规则 " + name)
    resource = base + "processor_list/supplies/" + name + ".json"
    rules = json.loads(archive.read(resource))["processors"][0]["rules"]
    materials = {}
    for rule in rules:
        match = rule["input_predicate"]
        if match["predicate_type"] != "minecraft:random_block_match":
            raise ValueError("补给应按箱位独立抽取 " + name)
        if abs(1 - match["probability"] - 1 / interval) > 0.000001:
            raise ValueError("箱子生成概率不符 " + name)
        if rule["block_entity_modifier"]["type"] != "minecraft:clear":
            raise ValueError("没有移除箱子的附加数据 " + name)
        block = match["block"].removeprefix("minecraft:")
        materials[block] = rule["output_state"].removeprefix("minecraft:")
    if materials != expected or len(rules) != len(expected):
        raise ValueError("补给替换范围或材料不符 " + name)


def check_first_visit(archive, area, interval, slots):
    """固定入口每个位置只建造一次，重访和旧版补发都不重新抽取"""
    functions = ROOT + "function/resonance/"
    task = "treasure/first_" + area
    build = archive.read(functions + area + "/build.mcfunction").decode()
    if build.count("run function sapphirelogic:resonance/" + task) != 1:
        raise ValueError("建造时没有按需放置补给 " + area)
    commands = archive.read(functions + task + ".mcfunction").decode()
    if "chests_v1 run return 1" not in commands or "chests_v1 set value 1b" not in commands:
        raise ValueError("首次补给与旧存档标记不一致 " + area)
    path = "supplies/one_in_" + str(interval)
    rule = json.loads(archive.read(ROOT + "predicate/" + path + ".json"))
    if rule["type"] != "minecraft:random_chance" or rule["chance"] != 1 / interval:
        raise ValueError("首次补给概率不符 " + area)
    points = set()
    for line in commands.splitlines():
        if "if predicate sapphirelogic:" + path in line:
            points.add(line.partition(" run setblock ")[2].partition(" minecraft:")[0])
    if len(points) != slots or commands.count(" run setblock ") != slots:
        raise ValueError("固定入口补给位置重复或漏放 " + area)
