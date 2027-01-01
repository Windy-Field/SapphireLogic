"""检查要交给玩家的 JAR，确保两个版本各自有完整的物品、配方和入口"""
import json
import sys
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

from archive_checks import CHINESE_TEXT, check_languages, item_name, read_json, require
from basic_checks import check_basics
from wire_checks import check_insulation
from progress_checks import check_circuits, check_resonance
from resonance_checks import check_energy, check_legacy

LICENSE = Path(__file__).resolve().parents[1] / "LICENSE"
RESONANCE = "sapphirelogic_resonance"
READER = RESONANCE + ":tape_reader"
ASSETS = "assets/" + RESONANCE + "/"
RESOURCE = "data/" + RESONANCE + "/"
METADATA = "fabric.mod.json"
GEM = "sapphirelogic:sapphire"
DIMENSION = "data/sapphirelogic/dimension/resonance.json"
SANCTUM = "data/sapphirelogic/worldgen/structure/resonance_sanctum.json"
CORE = RESONANCE + ":resonance_core"
FRAGMENT = RESONANCE + ":core_fragment"


def check_survival(archive, suffix):
    """比较成品的精准采集、时运、烧炼和两条制粉路线"""
    base = "data/sapphirelogic/"
    for ore in ("sapphire_ore", "deepslate_sapphire_ore"):
        loot = read_json(archive, base + "loot_table" + suffix + "/blocks/" + ore + ".json")
        choices = loot["pools"][0]["entries"][0]["children"]
        require(choices[0]["name"] == "sapphirelogic:" + ore, "精准采集产物错误")
        require(choices[1]["name"] == GEM, "矿石必须掉落蓝宝石")
        effects = json.dumps(choices[1])
        require("minecraft:ore_drops" in effects and "minecraft:fortune" in effects, "缺少钻石矿时运规则")
        require("minecraft:set_count" not in effects, "普通采掘每块矿只掉一颗蓝宝石")
    recipes = base + "recipe" + suffix + "/"
    for kind in ("smelting", "blasting"):
        result = read_json(archive, recipes + "sapphire_from_" + kind + ".json")["result"]
        require(item_name(result) == GEM, "烧炼必须得到蓝宝石")
        if isinstance(result, dict):
            require(result.get("count", 1) == 1, "每块矿石烧出一颗蓝宝石")
    for name, count in (("sapphire_dust", 4), ("sapphire_dust_from_amethyst", 2)):
        result = read_json(archive, recipes + name + ".json")["result"]
        require(item_name(result) == "sapphirelogic:sapphire_dust" and result["count"] == count, "制粉配方有误")


def check_volume(archive, root, pages):
    """从最终安装包逐页检查中英文，避免基础版缺页或混入附加章节"""
    shapes = []
    for language in ("zh_cn", "en_us"):
        chapters = read_json(archive, root + "handbook/" + language + ".json")
        require(len(chapters) == 6, "手册分册的章节数不符 " + root)
        shape = []
        for chapter in chapters:
            require(chapter["title"] and chapter["pages"], "手册存在空章节")
            for page in chapter["pages"]:
                require(page["title"] and page["parts"], "手册存在空页")
                parts = []
                for part in page["parts"]:
                    text = part["body"]
                    require(text.strip(), "手册出现空段落 " + page["title"])
                    if language == "en_us":
                        require(not CHINESE_TEXT.search(text), "英文手册中混入中文 " + page["title"])
                    parts.append(text.count("{period}"))
                shape.append(parts)
        require(len(shape) == pages, "手册页数不符 " + root)
        shapes.append(shape)
    require(shapes[0] == shapes[1], "手册中英文页码或段落不对应")


def check_cover(archive):
    """检查图集大小和实际播放顺序，最后一帧合回封面时不重复停顿"""
    path = "assets/sapphirelogic/textures/item/handbook.png"
    image = archive.read(path)
    width = int.from_bytes(image[16:20], "big")
    height = int.from_bytes(image[20:24], "big")
    require(width > 0 and height % width == 0, "手册贴图应为等大的正方形帧")
    count = height // width
    require(count >= 3, "手册缺少开合过渡帧")
    animation = read_json(archive, path + ".mcmeta")["animation"]
    order = []
    for frame in animation["frames"]:
        duration = animation.get("frametime", 1)
        if isinstance(frame, dict):
            duration = frame.get("time", duration)
            frame = frame["index"]
        require(duration > 0, "手册动画帧时长必须大于零")
        order.append(frame)
    expected = list(range(count))
    expected.extend(range(count - 2, 0, -1))
    require(order == expected, "手册的物品动画没有从合拢到摊开再合拢")


def check_handbook(archive, info, suffix, languages):
    """同时验证客户端入口、界面、原版动态贴图和各年代的无序合成格式"""
    entry = "dev.sapphirelogic.tools.handbook.HandbookClient"
    require(entry in info["entrypoints"]["client"], "缺少手册客户端入口")
    check_plugin_entries(archive, info, ("client",))
    for name in ("HandbookScreen", "ScenePainter", "GuideBook"):
        path = "dev/sapphirelogic/tools/handbook/" + name + ".class"
        require(path in archive.namelist(), "手册缺少客户端实现 " + name)
    for language, labels in languages.items():
        require(labels["sapphirelogic.handbook.language"] == language, "手册语言与客户端不一致")
        require(labels["item.sapphirelogic.handbook"], "手册缺少物品名")
    recipe = read_json(archive, "data/sapphirelogic/recipe" + suffix + "/handbook.json")
    require(recipe["type"] == "minecraft:crafting_shapeless", "手册应当可以无序合成")
    ingredients = []
    for ingredient in recipe["ingredients"]:
        ingredients.append(item_name(ingredient))
    require(sorted(ingredients) == ["minecraft:book", GEM], "手册需要一本书和一颗蓝宝石")
    result = recipe["result"]
    require(item_name(result) == "sapphirelogic:handbook" and result.get("count", 1) == 1, "手册合成结果不符")
    model = read_json(archive, "assets/sapphirelogic/models/item/handbook.json")
    require(model["textures"]["layer0"] == "sapphirelogic:item/handbook", "手册没有使用开合贴图")
    check_cover(archive)
    check_volume(archive, "assets/sapphirelogic/", 23)


def check_addon_entries(addon, inner):
    """开发客户端和正式组合版共用这道检查，缺失类时在启动之前指出具体入口"""
    check_plugin_entries(addon, inner, ("sapphirelogic:viewer", "sapphirelogic:jade_client", "sapphirelogic:handbook"))
    check_volume(addon, ASSETS, 27)


def check_challenges(addon, inner, languages, game, suffix):
    """从实际嵌入的模组检查场地保护、自然生成模板和守卫的中英文名称"""
    config = "sapphirelogic.challenges.json"
    require(config in inner.get("mixins", []), "挑战区保护没有随模组加载")
    bars = "sapphirelogic.guardian_bars.json"
    require(bars in inner["mixins"], "守卫血条没有在组合版登记")
    display = read_json(addon, bars)
    overlays = ["GuardianBarMixin", "ArenaHintMixin"]
    if game != "26.4":
        overlays.append("WheelFaces")
    if game == "1.18.2":
        overlays.append("ExtensiblePartMixin")
    require(display.get("client") == overlays and not display.get("mixins"), "守卫血条与开战说明只能在客户端加载")
    for mixin in overlays:
        path = display["package"].replace(".", "/") + "/" + mixin + ".class"
        require(path in addon.namelist(), "缺少守卫界面 " + mixin)
    guard = read_json(addon, config)
    guards = (
        "ChallengeUseMixin", "ChallengePlacementMixin", "ChallengePistonMixin", "ChallengeExplosionMixin", "ChallengeFlowMixin",
        "GuardianSpawnMixin", "GuardianJoinMixin",
    )
    for mixin in guards:
        require(mixin in guard["mixins"], "挑战区保护缺少交互入口 " + mixin)
        location = guard["package"].replace(".", "/") + "/" + mixin + ".class"
        require(location in addon.namelist(), "挑战区保护缺少实现 " + location)
    for name in ("clock_court", "induction_forge", "induction_forge_vault",
                 "induction_forge_timed", "induction_forge_vault_timed", "last_station"):
        template = "data/sapphirelogic/structure" + suffix + "/" + name + ".nbt"
        require(addon.read(template), "缺少地标 " + name)
    for name in ("clockwork", "clockwork_open", "listener", "listener_open", "listener_lights"):
        require(addon.read(ASSETS + "textures/entity/" + name + ".png"), "守卫缺少铜甲材质 " + name)
    for words in languages.values():
        for name in ("beacon_ray", "clockwork_soldier", "pendulum_colossus", "copper_knight", "listener"):
            require(words.get("entity." + RESONANCE + "." + name), "生物缺少名称 " + name)


def check_memory(archive, suffix, languages):
    """检查存储单元的世界模型、装配页、掉落物与两个层次的接线图"""
    assets = "assets/sapphirelogic/"
    states = read_json(archive, assets + "blockstates/memory_cell.json")
    for layer in states["multipart"]:
        model = layer["apply"]["model"].split(":")[1]
        read_json(archive, assets + "models/" + model + ".json")
    for name in ("memory_cell", "memory_cell_logic"):
        path = assets + "textures/gui/workbench/" + name + ".png"
        require(path in archive.namelist(), "装配台缺少贴图 " + name)
    for language, labels in languages.items():
        for key in ("block.sapphirelogic.memory_cell", "sapphirelogic.memory.joined", "sapphirelogic.bench.diagram"):
            require(labels.get(key), "存储单元缺少译名 " + language + " " + key)
    loot = read_json(archive, "data/sapphirelogic/loot_table" + suffix + "/blocks/memory_cell.json")
    result = loot["pools"][0]["entries"][0]["name"]
    require(result == "sapphirelogic:memory_cell", "存储单元掉落错误")
    index = archive.read("META-INF/services/dev.sapphirelogic.tools.workbench.AssemblyRecipe")
    require(b"dev.sapphirelogic.content.recipe.MemoryCellRecipes" in index, "装配台没有收录存储单元")


def check_reader(archive, suffix, game):
    """核对旧存档使用的注册名、读头模型、合成、掉落、工具和双语界面"""
    files = set(archive.namelist())
    for name in ("TapeCode", "Transport"):
        require("dev/sapphirelogic/tools/machine/" + name + ".class" in files, "缺少读带机控制类 " + name)
    for name in ("ReaderModule", "ReaderBlock", "ReaderScreen", "ReaderEntity", "ReaderMenu"):
        require("dev/sapphirelogic/content/machine/" + name + ".class" in files, "读带机不完整 " + name)
    folder = "models/item/"
    if game == "26.4":
        folder = "items/"
    for name in ("punched_tape", "tape_reader"):
        require(ASSETS + folder + name + ".json" in files, "缺少背包模型 " + name)
    state = read_json(archive, ASSETS + "blockstates/tape_reader.json")
    for part in state["multipart"]:
        model = part["apply"]["model"].split(":")[1]
        require(ASSETS + "models/" + model + ".json" in files, "读头或机身模型缺失")
    drop = read_json(archive, RESOURCE + "loot_table" + suffix + "/blocks/tape_reader.json")
    recipe = read_json(archive, RESOURCE + "recipe" + suffix + "/tape_reader.json")
    require(item_name(recipe["result"]) == READER, "读带机合成产物错误")
    require(drop["pools"][0]["entries"][0]["name"] == READER, "读带机掉落错误")
    pickaxe = read_json(archive, "data/minecraft/tags/block" + suffix + "/mineable/pickaxe.json")
    require(READER in pickaxe["values"], "读带机没有登记采掘工具")
    languages = check_languages(archive, ASSETS)
    require("item." + RESONANCE + ".punched_tape" in languages["en_us"], "缺少纸带译名")


def check_passage(addon, game, suffix):
    """对内嵌的实际成品核对两端入口、背包物品、采掘工具和碎片来源"""
    files = set(addon.namelist())
    path = SANCTUM
    if game == "1.18.2":
        path = path.replace("/structure/", "/configured_structure_feature/")
    ruins = read_json(addon, path)
    if game == "1.18.2":
        ruins = ruins["config"]
    require(ruins.get("dimension") == "minecraft:overworld", "共鸣遗迹必须生成在主世界")
    require("data/sapphirelogic/structure" + suffix + "/return_altar.nbt" in files, "组合版缺少回程祭坛")
    corners = read_json(addon, RESOURCE + "tags/block" + suffix + "/altar_corners.json")
    require(len(corners["values"]) == 8, "切制铜块的氧化或涂蜡状态有遗漏")
    model_folder = "items/"
    if game != "26.4":
        model_folder = "models/item/"
    for name in ("resonance_core", "core_fragment"):
        read_json(addon, ASSETS + model_folder + name + ".json")
    read_json(addon, ASSETS + "blockstates/resonance_core.json")
    tools = read_json(addon, "data/minecraft/tags/block" + suffix + "/mineable/pickaxe.json")
    require(CORE in tools["values"], "镐无法回收门芯")
    # 生成时已验证遗迹的逐格布局，这里检查打包后有没有额外配方绕过遗迹
    loot = read_json(addon, "data/sapphirelogic/loot_table" + suffix + "/chests/resonance/resonance_sanctum.json")
    pool = loot["pools"][0]
    require(pool["rolls"] == 1 and len(pool["entries"]) == 1, "碎片需要单独的保底战利品池")
    require(pool["entries"][0]["name"] == FRAGMENT and "condition" not in pool and not pool.get("conditions"),
            "遗迹没有必出的碎片")
    folder = "recipe" + suffix + "/"
    main_recipe = RESOURCE + folder + "resonance_core.json"
    recipe = read_json(addon, main_recipe)
    materials = []
    for part in recipe["key"].values():
        materials.append(item_name(part))
    require(item_name(recipe["result"]) == CORE and FRAGMENT in materials, "共鸣门芯缺少碎片")
    for path in files:
        if "/" + folder in path and path.endswith(".json") and path != main_recipe:
            result = read_json(addon, path).get("result", {})
            if isinstance(result, (dict, str)):
                require(item_name(result) not in (CORE, FRAGMENT), "配方绕过遗迹探索 " + path)


def check_plugin_entries(archive, info, keys):
    """从实际包中检查入口类，避免只有模组说明却漏掉实现"""
    for key in keys:
        entries = info["entrypoints"].get(key, [])
        require(entries, "缺少可选联动入口 " + key)
        for entry in entries:
            implementation = entry.split("::", 1)[0]
            filename = implementation.replace(".", "/") + ".class"
            require(filename in archive.namelist(), "联动入口缺少实现 " + entry)


def check_optional_mods(archive, info):
    """三款查看器和 Jade 都由玩家选装，正式安装包不包含第三方库或测试类"""
    check_plugin_entries(archive, info, ("jei_mod_plugin", "rei_client", "emi", "jade", "sapphirelogic:jade_client"))
    for name in ("jei", "roughlyenoughitems", "emi", "jade", "techreborn", "energizedpower"):
        require(name not in info["depends"], "错误地强制依赖了 " + name)
    forbidden = ("mezz/jei/", "me/shedaniel/rei/", "dev/emi/emi/", "snownee/jade/",
                 "dev/sapphirelogic/resonance/check/")
    for filename in archive.namelist():
        require(not filename.startswith(forbidden), "成品混入第三方库或联动试验 " + filename)


def check_combined(archive, info, version, game, suffix):
    """打开组合版实际嵌入的谐振界，核对机器、世界和能源接口"""
    require(len(info["jars"]) == 1, "组合版必须包含且只包含一份谐振界")
    content = archive.read(info["jars"][0]["file"])
    with ZipFile(BytesIO(content)) as addon:
        inner = read_json(addon, METADATA)
        require(inner["id"] == RESONANCE, "内部模块不匹配")
        require(inner["version"] == version + "+" + game, "谐振界版本不一致")
        require(DIMENSION in addon.namelist(), "组合版缺少谐振界")
        if game != "26.4":
            check_legacy(addon, inner, game, suffix)
        check_passage(addon, game, suffix)
        check_addon_entries(addon, inner)
        languages = check_languages(addon, ASSETS)
        check_challenges(addon, inner, languages, game, suffix)
        check_resonance(addon, languages, game, suffix)
        for labels in languages.values():
            for station in ("stone_mill", "resonance_kiln"):
                title = labels.get("emi.category.sapphirelogic." + station)
                require(title and title == labels["block." + RESONANCE + "." + station], "工作站分类名称不同步")
        for name in ("mill/grain", "mill/gravel"):
            tag = read_json(addon, RESOURCE + "tags/item" + suffix + "/" + name + ".json")
            require("minecraft:flint" not in tag["values"], "加工标签混入测试用的冲突原料")
        require(ASSETS + "blockstates/tape_reader.json" not in addon.namelist(), "谐振界重复注册读带机")
        for name in ("sapphire_dynamo", "sapphire_motor", "water_wheel", "drive_shaft"):
            read_json(addon, ASSETS + "blockstates/" + name + ".json")
        require(len(inner.get("jars", [])) == 1, "谐振界必须自带一份能源接口")
        energy = addon.read(inner["jars"][0]["file"])
        with ZipFile(BytesIO(energy)) as library:
            check_energy(library, inner)


def check_edition(path, edition, version, game):
    """读取实际 JAR 检查版别和游戏版本，避免同名旧包混入"""
    with ZipFile(path) as archive:
        info = read_json(archive, METADATA)
        require(info["id"] == "sapphirelogic", "电路模组 ID 错误")
        require(archive.read("LICENSE") == LICENSE.read_bytes(), "安装包内的许可证与源码不符")
        require(info["version"] == version and info["depends"]["minecraft"] == game, "版本不对 " + str(path))
        require(info["custom"]["sapphirelogic:edition"] == edition.capitalize(), "版别不匹配 " + str(path))
        require(DIMENSION not in archive.namelist(), "共用电路包含了维度文件")
        languages = check_languages(archive, "assets/sapphirelogic/")
        for labels in languages.values():
            for path_id in ("main", "mechanics", "nature"):
                key = "itemGroup.sapphirelogic." + path_id
                require(labels.get(key), "缺少独立创造栏的名称 " + key)
        for name in archive.namelist():
            require(not name.startswith("dev/sapphirelogic/resonance/"), "共用代码混入谐振界 " + name)
            require(not name.endswith("DustOreModule"), "已删除的矿物服务仍在包中")
            require(not name.endswith("_spawn_egg.json"), "共用电路混入了谐振界的刷怪蛋")
            require("resonance_sanctum" not in name, "共用电路混入主世界共鸣遗迹")
            require("resonance_core" not in name and "core_fragment" not in name, "共用电路混入门芯或碎片")
            if name.endswith(".jar"):
                require(edition == "combined", "基础版混入了其他模组 " + name)
        suffix = ""
        if game not in ("26.4", "1.21.1"):
            suffix = "s"
        check_optional_mods(archive, info)
        check_handbook(archive, info, suffix, languages)
        check_reader(archive, suffix, game)
        check_memory(archive, suffix, languages)
        check_circuits(archive, suffix, game)
        check_basics(archive, suffix, game, languages)
        check_insulation(archive, suffix, game, languages)
        check_survival(archive, suffix)
        if edition == "combined":
            check_combined(archive, info, version, game, suffix)
        else:
            require(not info.get("jars") and RESONANCE not in info["depends"], "基础版依赖谐振界")


if __name__ == "__main__":
    with ZipFile(sys.argv[1]) as development:
        check_addon_entries(development, read_json(development, METADATA))
