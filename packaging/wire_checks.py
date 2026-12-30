"""从打包后的模型、掉落表、伤害标签和客户端配置检查蓝晶线"""
import json

from archive_checks import item_name, read_json, require

ASSETS = "assets/sapphirelogic/"
ROOT = "data/sapphirelogic/"
COVER_HEIGHT = 2
MAX_SURFACE_GAP = 0.1
ROUTES = {"north_south", "east_west", "south_west", "north_west", "north_east", "south_east"}
SURFACES = ("straight", "across", "north", "south", "east", "west", "bend")
SHOCK_TAGS = (
    "bypasses_armor", "bypasses_cooldown", "bypasses_shield", "no_impact",
    "no_knockback", "bypasses_enchantments", "bypasses_resistance"
)
LABELS = ("effect.sapphirelogic.shock", "death.attack.sapphirelogic.shock", "item.sapphirelogic.insulating_cover")
WIRE_TOOLS = (
    "WireShock", "WireCover", "ShockEffect", "ShockDamage", "WireLayers", "CrossingBlock", "WireChannel",
    "TraceShape", "WirePlatform", "SapphireWireBlock", "WireRoute", "WireLayout"
)


def check_insulation(archive, suffix, game, languages):
    """两个版别都要能铺线、分层拆卸、检查触电并显示对应图标"""
    for words in languages.values():
        for key in LABELS:
            require(words.get(key), "缺少触电或盖板的名称 " + key)
    for tool in WIRE_TOOLS:
        path = "dev/sapphirelogic/tools/wire/" + tool + ".class"
        require(path in archive.namelist(), "缺少电击或绝缘逻辑 " + path)
    check_breaking(archive)
    check_plate(archive)
    check_crossings(archive)
    check_materials(archive, suffix)
    check_shock(archive, game)


def check_breaking(archive):
    """客户端不能先把交叉点清空，独立服务端也不能加载客户端类"""
    config = read_json(archive, "sapphirelogic.ports.json")
    hook = "CrossingBreakMixin"
    require(hook in config.get("client", []), "缺少客户端交叉线拆卸处理")
    require(hook not in config["mixins"], "拆线预测不能在独立服务端加载")
    package = config["package"].replace(".", "/")
    require(package + "/" + hook + ".class" in archive.namelist(), "拆线处理类未打包")


def check_plate(archive):
    """检查盖板、爬坡接缝和选中的物品，模型高度按十六分之一格填写"""
    for location in ("block", "item"):
        prefix = location + "/insulating_cover"
        read_json(archive, ASSETS + "models/" + prefix + ".json")
        require(archive.read(ASSETS + "textures/" + prefix + ".png"), "缺少盖板贴图 " + location)
    plate = read_json(archive, ASSETS + "models/block/insulating_cover.json")
    element = plate["elements"][0]
    require(element["from"] == [0, 0, 0] and element["to"] == [16, COVER_HEIGHT, 16], "盖板应高八分之一格")
    riser = read_json(archive, ASSETS + "models/block/insulating_riser.json")
    require(riser["elements"][0]["from"][1] == COVER_HEIGHT, "台阶侧面的盖板接缝错位")
    dust = read_json(archive, ASSETS + "blockstates/sapphire_dust.json")
    require("covered" in json.dumps(dust), "蓝晶粉没有显示盖板的状态")


def check_crossings(archive):
    """检查六种走向和两层独立着色，粉线离板面只留消除闪烁的小间隙"""
    states = read_json(archive, ASSETS + "blockstates/wire_crossing.json")
    pairs = set()
    for part in states["multipart"]:
        condition = part.get("when", {})
        if condition.get("top") == "sapphire|redstone":
            pairs.add(condition["lower"])
    require(pairs == ROUTES, "交叉点缺少方向")
    texture = archive.read(ASSETS + "textures/block/crossing_bend.png")
    require(int.from_bytes(texture[16:20], "big") == 16, "上层转角像素尺寸不对")
    for key in SURFACES:
        model = read_json(archive, ASSETS + "models/block/crossing_" + key + ".json")
        if key != "bend":
            reference = "middle"
            if key in ("across", "east", "west"):
                reference = "across"
            ground = read_json(archive, ASSETS + "models/block/sapphire_wire_" + reference + ".json")
            require(model["textures"]["line"] == ground["textures"]["line"], "上层没有沿用地面粉线材质")
        for element in model["elements"]:
            top = element["to"][1]
            require(COVER_HEIGHT < top <= COVER_HEIGHT + MAX_SURFACE_GAP, "粉线必须贴着盖板表面 " + key)
            if "up" in element["faces"]:
                require(element["from"][1] == top, "粉线表面应当平整 " + key)
            for face in element["faces"].values():
                require(face["tintindex"] == 1, "上层冒用了下层着色")


def check_materials(archive, suffix):
    """同样的盖板配方用于单层和双层，失去支撑时按实际安装的材料掉落"""
    recipe = read_json(archive, ROOT + "recipe" + suffix + "/insulating_cover.json")
    materials = []
    for part in recipe["ingredients"]:
        materials.append(item_name(part))
    require(recipe["type"] == "minecraft:crafting_shapeless", "绝缘盖板应当可以无序合成")
    require(sorted(materials) == ["minecraft:glass_pane", "minecraft:leather"], "盖板应当使用皮革和玻璃板")
    result = recipe["result"]
    cover = "sapphirelogic:insulating_cover"
    require(item_name(result) == cover and result["count"] == 4, "盖板合成结果错误")
    root = ROOT + "loot_table" + suffix + "/blocks/"
    pools = read_json(archive, root + "sapphire_dust.json")["pools"]
    require(len(pools) == 2 and pools[1]["entries"][0]["name"] == cover, "盖板掉落物有误")
    require("covered" in json.dumps(pools[1]), "裸线也会掉落盖板")
    pools = read_json(archive, root + "wire_crossing.json")["pools"]
    require(len(pools) == 4, "双层粉线掉落配置不完整")
    require("redstone" in json.dumps(pools[3]) and "sapphire" in json.dumps(pools[2]), "上层材料丢失")


def check_shock(archive, game):
    """旧版由伤害类绕过护甲和魔法减伤，新版使用原版伤害标签"""
    icon = archive.read(ASSETS + "textures/mob_effect/shock.png")
    width = int.from_bytes(icon[16:20], "big")
    height = int.from_bytes(icon[20:24], "big")
    require((width, height) == (18, 18), "触电图标尺寸错误")
    if game in ("1.18.2", "1.19.2"):
        return
    shock = read_json(archive, ROOT + "damage_type/shock.json")
    require(shock["message_id"] == "sapphirelogic.shock", "触电伤害类型没有独立提示")
    tags = list(SHOCK_TAGS)
    if game in ("26.4", "1.21.1"):
        tags.append("bypasses_wolf_armor")
    for tag in tags:
        entries = read_json(archive, "data/minecraft/tags/damage_type/" + tag + ".json")
        require("sapphirelogic:shock" in entries["values"], "触电伤害缺少标签 " + tag)
