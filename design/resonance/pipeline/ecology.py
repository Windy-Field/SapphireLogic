"""按实际导出的内容核验生态、时钟、村庄和战利品，不依赖截图判断"""
import gzip
import json
from collections import Counter

from pipeline.structure import field, string
from treasure.chances import supply
from treasure.expedition import COTTAGES, DOCK, OUTCROP, PRISM, SKY, WATERWORKS, WORKSHOP
from treasure.rewards import FINALE, STATIONS, VALLEY
from treasure.survey import SURVEY
from worldgen.daylight import CLOCK_RATE, TIMELINES, OverworldRules
from worldgen.relief import WORLD_ID
from worldgen.terrain import REGIONS

ROOT = "data/sapphirelogic/"
SPAWNS = "minecraft:gameplay/natural_mob_spawns"


def check_time(archive, original):
    """对比原版睡眠、天光、月相和村民时间表，允许时钟名和维度内引用不同"""
    clock = json.loads(archive.read(ROOT + "dimension_type/resonance.json"))
    if clock.pop("default_clock") != WORLD_ID:
        raise ValueError("谐振界必须使用独立的时钟")
    timelines = clock.pop("timelines")
    rules = original.dimension.copy()
    rules.pop("default_clock")
    rules.pop("timelines")
    if rules != clock:
        raise ValueError("维度光照、床或刷怪规则偏离主世界")
    for name in TIMELINES:
        if "sapphirelogic:resonance/" + name not in timelines:
            raise ValueError("维度缺少日程 " + name)
        table = json.loads(archive.read(ROOT + "timeline/resonance/" + name + ".json"))
        expected = original.timelines[name].copy()
        expected["clock"] = WORLD_ID
        if table != expected:
            raise ValueError("日程和原版不一致 " + name)
    setup = archive.read(ROOT + "function/resonance/start_clock.mcfunction").decode("utf-8")
    if CLOCK_RATE != 2 or "time of sapphirelogic:resonance rate 2" not in setup:
        raise ValueError("谐振界的时钟速率应为主世界的两倍")


def check_biomes(archive, original, logic):
    """每个群系都保留原版同类群系的矿层与生物，并检查维度以外没有附加生物"""
    for region in REGIONS:
        path = ROOT + "worldgen/biome/" + region.name + ".json"
        saved = json.loads(archive.read(path))
        ores = saved["features"][6]
        if ores != original.minerals(region.name, logic):
            raise ValueError("地下矿层次序错误 " + region.name)
        if "minecraft:ore_diamond" not in ores or "minecraft:ore_redstone" not in ores:
            raise ValueError("缺少原版钻石矿或红石矿 " + region.name)
        template = {"attributes": {}}
        original.climate(region.name, template)
        for key in ("has_precipitation", "temperature", "downfall"):
            if saved[key] != template[key]:
                raise ValueError("气候有误 " + region.name)
        expected = template["attributes"][SPAWNS]["argument"]["spawns_by_category"]
        actual = saved["attributes"][SPAWNS]["argument"]["spawns_by_category"]
        for category, entries in expected.items():
            for entry in entries:
                if entry not in actual[category]:
                    raise ValueError("原版刷怪表丢失 " + entry["type"])


def check_caches(archive, logic):
    """关联落地模板和战利品表，解谜后生成的回信箱单独检查"""
    boxes = VALLEY + COTTAGES + SURVEY + [WORKSHOP]
    if "fabric.mod.json" in archive.namelist():
        boxes.append(WATERWORKS)
    if logic:
        boxes.extend(STATIONS + SKY)
    # 固定村只把必有的箱子写入分片，其余箱子由首次建造函数抽取
    repeated = set()
    for box in VALLEY + COTTAGES + [WORKSHOP]:
        if supply("echo_vale", box.metadata()) is None:
            repeated.add(box)
    if logic:
        repeated.update(STATIONS + SKY)
        repeated.difference_update((OUTCROP, DOCK, PRISM))
    tables = Counter()
    for path in archive.namelist():
        if path.endswith(".nbt") and path.startswith(ROOT + "structure/"):
            raw = gzip.decompress(archive.read(path))
            for box in boxes:
                if field(8, "LootTable", string(box.loot_id)) in raw:
                    tables[box.path] = tables[box.path] + 1
    for box in boxes:
        if box == FINALE:
            reply = archive.read(ROOT + "function/resonance/treasure/reply.mcfunction").decode("utf-8")
            if box.loot_id not in reply:
                raise ValueError("缺少解谜回信箱")
        elif box.path in ("needle", "willow"):
            if tables[box.path] != 3:
                raise ValueError("浮岛原型、变体与完整主站应各有一个模板 " + box.path)
        elif box in repeated:
            if tables[box.path] != 2:
                raise ValueError("固定模板和野外模板应各有一份战利品 " + box.path)
        elif tables[box.path] != 1:
            raise ValueError("建筑藏箱数量异常 " + box.path + " " + str(tables[box.path]))
    print("Loot locations", len(boxes), "unique", len(tables))


def check_farm(site):
    """两块田每格都在水源四格内，五个床头均可到达"""
    if site.blocks.get((29, 68, 37)) != "composter":
        raise ValueError("农夫工作站缺失")
    if site.blocks.get((29, 70, 37), "air") == "air":
        raise ValueError("堆肥桶上缺少防踩田顶棚")
    for height in (68, 69):
        if site.blocks.get((30, height, 37), "air") != "air":
            raise ValueError("堆肥桶一侧的工作位置被挡")
    crops = 0
    for center in (25, 35):
        if site.blocks[(center, 67, 39)] != "water":
            raise ValueError("田心缺水")
        for x in range(center - 3, center + 4):
            for z in range(35, 44):
                if (x, z) == (center, 39):
                    continue
                if "farmland" not in site.blocks[(x, 67, z)] or "[age=" not in site.blocks[(x, 68, z)]:
                    raise ValueError("田地缺少作物 " + str((x, z)))
                crops = crops + 1
    beds = 0
    for point, block in site.blocks.items():
        if "_bed[part=head" in block:
            beds = beds + 1
            x, y, z = point
            if site.blocks.get((x, y + 1, z), "air") != "air":
                raise ValueError("床头上方被遮挡 " + str(point))
    if crops != 124 or beds != 5:
        raise ValueError("田庄与床位数量错误")


def check_startup(archive, logic):
    """检查实际发给游戏的加载清单，既要保护昼夜时钟也要让每座断环能回应"""
    tag = json.loads(archive.read("data/minecraft/tags/function/load.json"))
    tasks = tag["values"]
    if tag["replace"] or len(tasks) != len(set(tasks)):
        raise ValueError("原版加载标签被覆盖或重复")
    if "sapphirelogic:resonance/start_clock" not in tasks:
        raise ValueError("新世界不会启动独立时钟")
    if ("sapphirelogic:resonance/station/listen" in tasks) != logic:
        raise ValueError("野外潮汐站监听任务和版本不匹配")
    for task in tasks:
        namespace, name = task.split(":")
        archive.read(f"data/{namespace}/function/{name}.mcfunction")


def check_ecology(archive, logic):
    """原版、基础版和完整附加模组分别校验"""
    rules = OverworldRules()
    check_startup(archive, logic)
    check_time(archive, rules)
    check_biomes(archive, rules, logic)
    check_caches(archive, logic)
