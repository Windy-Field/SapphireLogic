"""检查回声谷的方块、关键通道和三个版本之间的资源边界"""
import gzip
import json
from pathlib import Path
from zipfile import ZipFile

from creatures.fauna import population
from pipeline.manifest import NAMESPACE, VERSION
from pipeline.wording import check_messages
from pipeline.room_checks import check_buildings, check_village
from pipeline.clock_checks import check_clock
from pipeline.station_checks import check_station
from pipeline.forge_checks import check_forge
from pipeline.workshop_checks import check_workshop
from pipeline.sanctum_checks import check_sanctums
from pipeline.ecology import check_ecology, check_farm
from pipeline.supply_checks import check_supplies
from buildings.names import STRUCTURE_NAMES
from buildings.vale import build_vale
from buildings.belfry import bell_tower
from buildings.clockcourt import court
from buildings.skyports import prism_arch, sky_dock
from buildings.waypoints import waystation, wind_lookout
from buildings.weaving import loom_house
from buildings.weir import tide_weir
from buildings.waterworks import build as waterworks
from buildings.timber import STAIR_CLEARANCE
from pipeline.structure import field, string
from pipeline.validation import check_computer, check_landmarks, check_machine, placements
from worldgen.terrain import REGION_NAMES
from pack import Pack
from treasure.survey import SURVEY
from treasure.sanctum import RELIQUARY
from treasure.expedition import COTTAGES, SKY, VAULT, VAULT_TABLE, WATERWORKS, WORKSHOP
from treasure.rewards import VALLEY, STATIONS, BRIDGE, PYRAMID, DUNGEON

DESIGN = Path(__file__).resolve().parent
OUTPUT = DESIGN.parents[1] / "build" / "resonance"
ENTRY_HINTS = ("clock_court", "induction_forge", "last_station", "creative", "peaceful")
VALUABLE = {
    "diamond_block", "gold_block", "emerald_block", "iron_block", "netherite_block",
    "lapis_block", "coal_block", "redstone_block", "raw_gold_block", "raw_iron_block",
    "ancient_debris", "raw_copper_block", "copper_block"
}


def require(test, message):
    """检查失败时终止构建前的核对，并说明具体原因"""
    if not test:
        raise ValueError(message)


def check_materials(site):
    """河谷与野外遗迹只使用原版材料，不用矿石或贵重金属储存块"""
    for position, state in site.blocks.items():
        name = state.partition("[")[0]
        if ":" in name:
            require(name.startswith("minecraft:"), f"{position} 使用了 {name}")
            name = name.split(":")[1]
        require(name not in VALUABLE and not name.endswith("_ore"), f"{position} 使用了 {name}")


def check_pen(site):
    """检查鹿舍每一排围栏和门框，确保完整村庄的拼图也带有横杆"""
    for x in range(-22, -10):
        for z in (-10, 0):
            block = site.blocks[(x, 68, z)]
            if not block.startswith("spruce_fence_gate"):
                require("east=true" in block and "west=true" in block, "围栏东西向缺口 " + str((x, z)))
    for z in range(-9, 0):
        for x in (-23, -10):
            block = site.blocks[(x, 68, z)]
            if not block.startswith("spruce_fence_gate"):
                require("north=true" in block and "south=true" in block, "围栏南北向缺口 " + str((x, z)))
    for x in range(-24, -8):
        for z in range(-11, 2):
            require(site.blocks.get((x, 68, z)) != "flowering_azalea", "牧栏边存在可翻越的灌木")


def check_site(site):
    """回声谷的通道、路灯和水轮必须能被找到"""
    check_materials(site)
    require(site.blocks[(6, 70, -7)] == "waxed_oxidized_cut_copper", "水轮轴心丢失")
    for x in range(-12, 13):
        for z in range(9, 12):
            walkable = False
            for y in range(67, 71):
                state = site.blocks.get((x, y, z), "")
                if state == "polished_andesite" or state.startswith("stone_brick_stairs"):
                    walkable = True
                    for above in (y + 1, y + 2):
                        check_space(site, x, above, z)
            require(walkable, f"桥面缺口 {x} {z}")
    for x, z in [(-18, -15), (13, -12), (23, -9)]:
        check_space(site, x, 68, z)
        check_space(site, x, 69, z)
    for z in (4, 6, 8):
        require(site.blocks[(21, 67, z)] == "redstone_lamp", "测试灯被道路覆盖")
        require(site.blocks[(21, 68, z)] == "stone_pressure_plate", "压力板被植物覆盖")


def check_space(site, x, y, z):
    """通道上方不能有挡住玩家的方块"""
    state = site.blocks.get((x, y, z), "air")
    require(state == "air", f"通道被挡住 {x} {y} {z} {state}")


def check_stairs(site):
    """玩家跨半级时身体仍在前一格，不能只检查正上方两格"""
    for point, state in site.blocks.items():
        material = state.partition("[")[0]
        if material not in ("spruce_stairs", "stone_brick_stairs", "deepslate_brick_stairs"):
            continue
        if "half=top" in state:
            continue
        x, y, z = point
        for offset in range(1, STAIR_CLEARANCE + 1):
            check_space(site, x, y + offset, z)


def check_resources(archive, creatures, logic):
    """校验维度、入口、结构文件以及各版本专有资源"""
    files = set(archive.namelist())
    root = "data/sapphirelogic/"
    functions = root + "function/"
    require(archive.testzip() is None, "压缩包不完整")
    sanctum = root + "worldgen/structure/resonance_sanctum.json"
    require((sanctum in files) == creatures, "主世界遗迹只能进入组合版")
    require(root + "dimension/resonance.json" in files, "缺少维度定义")
    require(functions + "land.mcfunction" in files, "缺少地面入口")
    require(functions + "leave.mcfunction" in files, "缺少返回命令")
    leave = archive.read(functions + "leave.mcfunction").decode("utf-8")
    require("gamemode=creative" in leave, "生存模式不能通过命令跳过祭坛")
    require(("tag @s add sl_vale_return" in leave) == creatures, "组合版需要通过个人入口和出生点回程")
    require(("run tp @s 0.5 240 0.5" in leave) != creatures, "只有独立预览可以从原点上空返回")
    require((functions + "enter.mcfunction" in files) == logic, "空中站与版本不匹配")
    require(("fabric.mod.json" in files) == creatures, "生物附加模组入口有误")
    for path in files:
        check_messages(archive, path)
        if path.endswith(".nbt"):
            content = gzip.decompress(archive.read(path))
            computer = path.startswith(root + "structure/computer/") or path == root + "structure/tide_court.nbt"
            if not computer:
                require(b"minecraft:sign" not in content, "非计算机场地仍有教学牌 " + path)
            elif path.endswith("tide_court.nbt"):
                require(b"sign.sapphirelogic.steps.1" in content, "演算庭缺少原有控制标签")
            if not logic:
                # 原版箱子可以引用数据包自己的战利品表，只有方块 ID 需要保持原版
                for chest in VALLEY + SURVEY + [WORKSHOP] + COTTAGES:
                    link = field(8, "LootTable", string(chest.loot_id))
                    content = content.replace(link, b"")
                require(b"sapphirelogic:" not in content, path + " 引用了模组方块")
                require(NAMESPACE.encode() not in content, path + " 引用了附加模组方块")
        if path.endswith(".json") or path.endswith(".mcmeta"):
            content = archive.read(path)
            json.loads(content)
            if not logic:
                require(b"sapphirelogic:ore_" not in content, path + " 引用了模组矿脉")
        if path.endswith(".json") or path.endswith(".mcfunction"):
            if not creatures:
                require(NAMESPACE.encode() not in archive.read(path), path + " 引用了附加模组生物")
    check_ecology(archive, logic)
    check_landmarks(archive, check_materials)
    check_clock(archive, creatures, logic)
    check_forge(archive, creatures)
    check_station(Pack(), archive, creatures)
    check_chests(archive, creatures, logic)
    check_supplies(archive, logic)
    village = placements(archive, "echo_vale")
    require(bool(village), "回声谷没有放置建筑")
    for command in village:
        key = command.split()[2].removeprefix("sapphirelogic:")
        require(root + "structure/" + key + ".nbt" in files, "找不到结构 " + key)


def check_chests(archive, addon, logic):
    """检查每个地点的主表、可选物品标签、扩展子表和解谜条件"""
    root = "data/sapphirelogic/"
    boxes = VALLEY + SURVEY + [WORKSHOP] + COTTAGES
    if addon:
        boxes.extend([WATERWORKS, RELIQUARY])
    if logic:
        boxes.extend(STATIONS)
        boxes.extend(SKY)
    for chest in boxes:
        table = "chests/resonance/" + chest.path
        contents = archive.read(root + "loot_table/" + table + ".json")
        pools = json.loads(contents)["pools"]
        expected = len(chest.required) + 2
        if addon and chest.track:
            expected = expected + 1
        require(len(pools) == expected, "战利品池重复或缺失 " + table)
        if chest == VAULT:
            require(chest.vanilla_table == VAULT_TABLE, "零号寄存匣应有独立的珍稀奖励")
        else:
            require(chest.vanilla_table in (PYRAMID, DUNGEON), "原版表名有误 " + table)
        base = pools[-2]
        reference = {"type": "minecraft:loot_table", "value": chest.vanilla_table}
        require(base == {"rolls": 1, "entries": [reference]}, "每箱只抽一次原版表 " + table)
        for index in range(len(chest.required)):
            fixed = pools[index]
            require(fixed["rolls"] == 1 and "condition" not in fixed, "保底池存在随机条件 " + table)
            require(fixed["entries"] == [chest.required[index]], "线索物品被替换 " + table)
        if addon and chest.track:
            code = int(chest.track, 2)
            tape = pools[len(chest.required)]["entries"][0]
            components = tape["modifier"]["components"]
            require(components["minecraft:custom_data"]["sapphirelogic_pattern"] == code, "纸带数据错误")
        extra = pools[-1]["entries"][0]
        require(extra["value"] == "#sapphirelogic:resonance/" + chest.path, "没有链接扩展表")
        entries = json.loads(archive.read(root + "tags/loot_table/resonance/" + chest.path + ".json"))
        require(entries["replace"] is False, "不应清空其他模组的战利品表")
        tag = json.loads(archive.read(root + "tags/item/resonance/supplies/" + chest.path + ".json"))
        require(tag["replace"] is False, "不应清空其他模组的物品")
        for value in tag["values"]:
            require(value["required"] is False, "整合包的材料不应是必需依赖")
        bonus = json.loads(archive.read(root + "loot_table/chests/resonance/extra/" + chest.path + ".json"))
        require(bonus["pools"][0]["entries"][0]["expand"] is True, "每次只应选一种物品")
    site = build_vale()
    for chest in VALLEY + [WORKSHOP] + COTTAGES:
        require(site.block_entities.get(chest.point) == chest.metadata(), "回声谷箱子缺失 " + chest.path)
    x, y, z = BRIDGE.point
    require("lock" not in BRIDGE.metadata(), "桥下暗箱不应上锁")
    require(BRIDGE.title == "桥下暗箱", "桥下暗箱不应显示钥匙提示")
    check_space(site, x, y + 1, z)
    check_space(site, x, y + 1, z + 1)
    welcome = archive.read(root + "function/resonance/echo_vale/welcome.mcfunction").decode()
    require("treasure/upgrade_bridge" in welcome, "旧存档进村时需要移除旧版灯笼锁")


def check_names(archive):
    """按注册名核对两种语言的群系、地标和实体，不把内部路径当作译名"""
    folder = f"assets/{NAMESPACE}/"
    species = population()
    for index, language in enumerate(("zh_cn", "en_us")):
        names = json.loads(archive.read(folder + "lang/" + language + ".json"))
        for region, pair in REGION_NAMES.items():
            key = "biome.sapphirelogic." + region
            require(names.get(key) == pair[index], "群系名不符 " + language + " " + key)
        for structure, pair in STRUCTURE_NAMES.items():
            key = "structure.sapphirelogic." + structure
            require(names.get(key) == pair[index], "建筑名不符 " + language + " " + key)
            archive.read("data/sapphirelogic/worldgen/structure/" + structure + ".json")
        # 计算机保留原来面板与标题。其他场地的开战说明只放在物品栏上方
        title = STRUCTURE_NAMES["tide_court"][index]
        require(names.get("notice.sapphirelogic.court") == title, "演算庭标题不符 " + language)
        for venue in ENTRY_HINTS:
            key = "arena.sapphirelogic_resonance." + venue
            require(names.get(key), "缺少开战提示 " + language + " " + key)
        for animal in species:
            title = animal.chinese
            egg = title + "刷怪蛋"
            if language == "en_us":
                title = animal.english
                egg = title + " Spawn Egg"
            entity_key = f"entity.{NAMESPACE}.{animal.path}"
            item_key = f"item.{NAMESPACE}.{animal.path}_spawn_egg"
            require(names.get(entity_key) == title, "生物名不符 " + language + " " + animal.path)
            if animal.creative_egg:
                require(names.get(item_key) == egg, "刷怪蛋名称不符 " + language + " " + animal.path)
            else:
                require(item_key not in names, "自然守卫不应带有刷怪蛋名称")
    print("Verified bilingual names:", len(REGION_NAMES), "biomes,", len(STRUCTURE_NAMES), "sites,", len(species), "species")


def check_species(archive):
    """逐一核对实体、模型与刷怪蛋，防止一种生物只生成半套资源"""
    textures = set()
    for animal in population():
        egg = animal.path + "_spawn_egg"
        folder = f"assets/{NAMESPACE}/"
        if animal.creative_egg:
            image = archive.read(folder + "textures/item/" + egg + ".png")
            require(image[16:24] == bytes.fromhex("0000001000000010"), "刷怪蛋图标不是 16 像素 " + egg)
            require(image not in textures, "两种刷怪蛋外观相同 " + egg)
            textures.add(image)
            model = json.loads(archive.read(folder + "items/" + egg + ".json"))
            require(model["model"]["model"] == NAMESPACE + ":item/" + egg, "刷怪蛋物品模型错误 " + egg)
            require(f"data/{NAMESPACE}/recipe/{egg}.json" not in archive.namelist(), "刷怪蛋不参与生存合成")
        else:
            for name in archive.namelist():
                require(egg not in name, "自然守卫不能手动生成 " + name)
        if animal.model == "MerchantModels":
            folder = f"assets/{NAMESPACE}/textures/entity/apron/"
            for suffix in (".png", "_rest.png"):
                image = archive.read(folder + animal.path + suffix)
                require(image[16:24] == bytes.fromhex("0000004000000040"), "村民服装贴图尺寸不对")
        for region, entry in animal.habitats.items():
            biome = json.loads(archive.read("data/sapphirelogic/worldgen/biome/" + region + ".json"))
            settings = biome["attributes"]["minecraft:gameplay/natural_mob_spawns"]
            table = settings["argument"]["spawns_by_category"]
            require(entry in table[animal.category], "刷怪表缺少 " + animal.path + " / " + region)
        if animal.category == "monster":
            require(bool(animal.drops), "敌对生物缺少掉落物 " + animal.path)
            loot_path = "data/" + NAMESPACE + "/loot_table/entities/" + animal.path + ".json"
            require(json.loads(archive.read(loot_path))["pools"] == animal.drops, "掉落表有误 " + animal.path)
        folder = "dev/sapphirelogic/resonance/content/creature/"
        for class_name in (animal.animal, animal.model):
            require(folder + class_name + ".class" in archive.namelist(), "缺少 " + class_name)
    prefix = "data/sapphirelogic/function/resonance/echo_vale/"
    arrivals = archive.read(prefix + "residents.mcfunction").decode("utf-8")
    visit = archive.read(prefix + "welcome.mcfunction").decode("utf-8")
    require("function sapphirelogic:resonance/echo_vale/residents" in visit, "进村时缺少入住检查")
    for animal in population():
        for index in range(len(animal.arrivals)):
            key = "resident_" + animal.path + "_" + str(index)
            require(key + ":1b" in arrivals, "未检查入住记录 " + key)
            require(key + " byte 1" in arrivals, "未保存入住记录 " + key)
    for skin in ("bright", "coat"):
        path = f"assets/{NAMESPACE}/textures/entity/{skin}.png"
        require(archive.read(path).startswith(b"\x89PNG"), "材质缺失 " + skin)


def main():
    """生成后执行，原版和附加模组都必须通过"""
    village = build_vale()
    check_site(village)
    check_stairs(village)
    powered = build_vale(powered=True)
    check_stairs(powered)
    check_village(village)
    check_village(powered)
    check_buildings()
    for build in (bell_tower, loom_house, tide_weir, waterworks, waystation, wind_lookout, sky_dock, prism_arch, court):
        check_stairs(build())
    check_pen(village)
    for z in range(-11, -3):
        rail = village.blocks.get((12, 68, z), "air")
        require(rail not in ("air", "short_grass"), "水车旁的护栏有缺口")
        check_space(village, 13, 68, z)
        check_space(village, 13, 69, z)
    check_farm(village)
    with ZipFile(OUTPUT / "EchoVale-Vanilla-26.4.zip") as plain:
        check_resources(plain, False, False)
        check_computer(plain, False)
    addon_file = OUTPUT / f"sapphirelogic-resonance-{VERSION}.jar"
    with ZipFile(OUTPUT / "Resonance-26.4.zip") as base, ZipFile(addon_file) as addon:
        check_resources(base, False, True)
        check_resources(addon, True, True)
        check_names(addon)
        check_species(addon)
        check_workshop(addon)
        check_sanctums(Pack(), addon)
        check_machine(Pack(), (base, addon), VALUABLE)
    print("Echo Vale and Resonance checks passed")


if __name__ == "__main__":
    main()
