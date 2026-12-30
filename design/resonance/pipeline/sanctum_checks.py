"""核对主世界遗迹和谐振界回程台实际交付的模型、战利品与合成路线"""
import gzip
import json

from buildings.altar import CENTER, place
from buildings.sanctum import CLOCK, CORE, PIT, SIDES, TORCH, village_altar
from buildings.vale import build_vale
from pipeline.manifest import NAMESPACE
from pipeline.validation import check_member
from treasure.sanctum import RELIQUARY
from worldgen.sanctuaries import NAME, models

ROOT = "data/sapphirelogic/"
MATERIALS = "data/" + NAMESPACE + "/"
FRAGMENT = NAMESPACE + ":core_fragment"


def check_layout(site, floor, radius, light, equipped):
    """逐格检查朝向、光源和安装空间，避免装饰挡住玩家或缺失关键部件"""
    center = "air"
    if equipped:
        center = CORE
    if site.blocks.get((0, floor, 0)) != center:
        raise ValueError("祭坛中心不符合所在维度 " + site.name)
    for height in (floor + 1, floor + 2):
        if site.blocks.get((0, height, 0), "air") != "air":
            raise ValueError("祭坛中心上方需要两格净空 " + site.name)
    for side in SIDES:
        for across in SIDES:
            x = side * radius
            z = across * radius
            if site.blocks.get((x, light, z)) != "sea_lantern":
                raise ValueError("祭坛柱顶缺少光源 " + site.name)
            if site.blocks.get((x, light + 1, z)) != "light_blue_stained_glass":
                raise ValueError("柱顶没有聚光晶面 " + site.name)
            if site.blocks.get((side, floor + 1, across)) != TORCH:
                raise ValueError("祭坛缺少蓝晶火把 " + site.name)
        for east, south in ((side, 0), (0, side)):
            if site.blocks.get((east, floor, south)) != "polished_deepslate":
                raise ValueError("振荡器底座被替换")
            top = site.blocks.get((east, floor + 1, south), "air")
            if equipped and east == -1:
                if not top.startswith(CLOCK):
                    raise ValueError("回程台没有振荡器")
            elif top != "air":
                raise ValueError("振荡器位置被占用 " + site.name)


def check_return(pack, archive):
    """检查村庄中真正落地的回程台和旧存档使用的独立模板"""
    valley = build_vale(powered=True)
    place(pack, valley)
    altar = village_altar()
    check_layout(altar, 0, 3, 5, True)
    x, y, z = CENTER
    for point, block in altar.blocks.items():
        east, height, south = point
        if valley.blocks.get((x + east, y + height, z + south)) != block:
            raise ValueError("回声谷模板与回程祭坛不符")
        opposite = altar.blocks.get((east, height, -south), "air")
        if block.partition("[")[0] != opposite.partition("[")[0]:
            raise ValueError("祭坛两侧不对称")
    saved = archive.read(ROOT + "structure/resonance/return_altar.nbt")
    if gzip.decompress(saved) != gzip.decompress(altar.encode()):
        raise ValueError("回程祭坛未正确写入安装包")


def check_ruins(archive):
    """每种风化外观都只给碎片，不含成品门芯或现成振荡器"""
    check_member(archive, NAME, NAME)
    entry = json.loads(archive.read(ROOT + "worldgen/structure/ruins/" + NAME + ".json"))
    if entry.get("dimension") != "minecraft:overworld":
        raise ValueError("传送遗迹只能出现在主世界")
    pool = json.loads(archive.read(ROOT + "worldgen/template_pool/ruins/" + NAME + ".json"))
    available = set()
    for choice in pool["elements"]:
        available.add(choice["element"]["location"])
    for site in models():
        check_layout(site, PIT, 5, 8, False)
        if "sapphirelogic:ruins/" + site.name not in available:
            raise ValueError("风化模板没有接入生成池")
        for block in site.blocks.values():
            if block.startswith(CLOCK) or block.startswith(CORE):
                raise ValueError("遗迹不得生成成品传送器件")
        if site.block_entities.get(RELIQUARY.point) != RELIQUARY.metadata():
            raise ValueError("未放置正确的碎片铜箱")
        saved = archive.read(ROOT + "structure/ruins/" + site.name + ".nbt")
        if gzip.decompress(saved) != gzip.decompress(site.encode()):
            raise ValueError("遗迹模板与安装包不一致 " + site.name)


def check_core(archive):
    """碎片必须从无条件的独立池获得，带回后仅靠主世界材料就能装配"""
    loot = json.loads(archive.read(ROOT + "loot_table/chests/resonance/" + NAME + ".json"))
    first = loot["pools"][0]
    if first != {"rolls": 1, "entries": [{"type": "minecraft:item", "name": FRAGMENT, "weight": 1}]}:
        raise ValueError("铜箱没有保底提供一枚门芯碎片")
    recipe = json.loads(archive.read(MATERIALS + "recipe/resonance_core.json"))
    keys = {"S": "sapphirelogic:sapphire", "A": "minecraft:amethyst_shard",
            "F": FRAGMENT, "C": "sapphirelogic:sapphire_contact"}
    if recipe["pattern"] != ["SAS", "CFC", "SAS"] or recipe["key"] != keys or recipe["result"]["id"] != CORE:
        raise ValueError("共鸣门芯的合成配方有误")
    unlock = json.loads(archive.read(MATERIALS + "advancement/recipes/resonance_core.json"))
    if FRAGMENT not in json.dumps(unlock):
        raise ValueError("获得门芯碎片后未解锁配方")
    drops = json.loads(archive.read(MATERIALS + "loot_table/blocks/resonance_core.json"))
    if drops["pools"][0]["entries"][0]["name"] != CORE:
        raise ValueError("回收门芯时物品丢失")
    for language in ("zh_cn", "en_us"):
        path = f"assets/{NAMESPACE}/lang/{language}.json"
        labels = json.loads(archive.read(path))
        for key in ("block." + NAMESPACE + ".resonance_core", "item." + NAMESPACE + ".core_fragment"):
            if not labels.get(key):
                raise ValueError("缺少门芯的物品名称 " + key)


def check_sanctums(pack, archive):
    """同时核对两端，避免只验证主世界入口"""
    check_return(pack, archive)
    check_ruins(archive)
    check_core(archive)
    print("Verified overworld ruins, guaranteed fragment, core recipe and return altar")
