"""独立核对基础版与组合版共用的装置，从成品读取注册清单、名称、模型、配方和掉落"""
from archive_checks import item_name, read_json, require

ASSETS = "assets/sapphirelogic/"
DATA = "data/sapphirelogic/"
SERVICES = "META-INF/services/dev.sapphirelogic.tools."
ITEMS = ("sapphire", "copper_wire", "sapphire_contact", "sapphire_dust", "insulating_cover", "handbook")
ORES = ("sapphire_ore", "deepslate_sapphire_ore")
SUPPLIES = ("sapphire_block", "sapphire_button", "sapphire_lever", "sapphire_torch", "sapphire_lamp")
DEVICES = ("assembly_bench", "amethyst_oscillator", "sapphire_delay", "signal_post")
DIRECTIONS = ("north", "east", "south", "west")
DELAY_RANGE = range(1, 21)
GATES = ("and", "or", "not", "xor", "nand", "nor", "xnor")
ASSEMBLY = {
    "signal_bridge": "SignalBridgeRecipes",
    "sapphire_codec": "SapphireCodecRecipes",
    "memory_cell": "MemoryCellRecipes"
}


def check_basics(archive, suffix, game, translations):
    """读带机和打孔纸带共用以前的注册域，在读带机专用检查中另行核对"""
    gates = []
    for name in GATES:
        gates.append(name + "_gate")
    blocks = ORES + SUPPLIES + DEVICES + tuple(gates) + tuple(ASSEMBLY)
    for item in ITEMS:
        check_item(archive, translations, game, item, "item")
    for block in blocks:
        check_item(archive, translations, game, block, "block")
    # 蓝晶粉有独立的铺设物品，交叉点本身不能出现在背包里
    for block in blocks + ("sapphire_dust", "wire_crossing"):
        require(read_json(archive, ASSETS + "blockstates/" + block + ".json"), "缺少方块状态 " + block)
        drops = read_json(archive, DATA + "loot_table" + suffix + "/blocks/" + block + ".json")
        require(drops["pools"], "缺少掉落物 " + block)
        if block in SUPPLIES + DEVICES + tuple(gates) + tuple(ASSEMBLY):
            result = drops["pools"][0]["entries"][0]["name"]
            require(result == "sapphirelogic:" + block, "掉落物不符 " + block)
    check_modules(archive)
    check_recipes(archive, suffix)
    check_posts(archive, translations)
    check_delay(archive, suffix, translations)


def check_item(archive, translations, game, name, kind):
    """核实背包图标，还有中英文客户端实际显示的名称"""
    folder = "models/item/"
    if game == "26.4":
        folder = "items/"
    model = read_json(archive, ASSETS + folder + name + ".json")
    require(model, "缺少物品模型 " + name)
    key = kind + ".sapphirelogic." + name
    for labels in translations.values():
        require(labels.get(key), "缺少名称 " + key)


def services(archive, path):
    """服务文件中的实现类也要实际存在，避免只写了索引却漏了编译文件"""
    entries = set()
    for line in archive.read(SERVICES + path).decode().splitlines():
        name = line.strip()
        if name:
            filename = name.replace(".", "/") + ".class"
            require(filename in archive.namelist(), "登记的实现没有打包 " + name)
            entries.add(name.rsplit(".", 1)[-1])
    return entries


def check_modules(archive):
    """七种逻辑门和三种板件通过装配台制作，不能只从工作台的配方目录判断"""
    gate_types = services(archive, "logic.GateModule")
    modules = services(archive, "block.BlockModule")
    for name in GATES:
        entry = name.capitalize() + "GateBlocks"
        require(entry in gate_types and entry in modules, "未收录逻辑门 " + name)
    cases = services(archive, "workbench.AssemblyRecipe")
    for name, entry in ASSEMBLY.items():
        require(entry in cases, "装配台缺少 " + name)
    require("SapphireDelayBlocks" in modules, "蓝晶延时器未注册")
    require("SapphireDelayRecipes" in services(archive, "recipe.RecipeModule"), "延时器配方未注册")
    require("SignalPostBlocks" in modules, "接线柱未注册")
    require("SignalPostRecipes" in services(archive, "recipe.RecipeModule"), "接线柱配方未注册")


def check_recipes(archive, suffix):
    """同时检查普通工作台的成品和每批接线柱的用料"""
    names = ("copper_wire", "sapphire_contact", "sapphire_dust", "insulating_cover", "handbook")
    for name in names + SUPPLIES + DEVICES:
        recipe = read_json(archive, DATA + "recipe" + suffix + "/" + name + ".json")
        require(item_name(recipe["result"]) == "sapphirelogic:" + name, "合成结果错误 " + name)
        if name == "signal_post":
            parts = []
            for value in recipe["ingredients"]:
                parts.append(item_name(value))
            expected = ["sapphirelogic:copper_wire", "sapphirelogic:copper_wire",
                        "sapphirelogic:insulating_cover", "sapphirelogic:sapphire_contact"]
            require(sorted(parts) == expected and recipe["result"]["count"] == 4, "接线柱用量错误")


def check_delay(archive, suffix, translations):
    """从成品核对合成用量、两种语言和各版实际使用的方块实体"""
    files = set(archive.namelist())
    for name in ("DelayBody", "DelayBlock", "DelayEntity"):
        require("dev/sapphirelogic/content/machine/" + name + ".class" in files, "延时器缺少 " + name)
    for labels in translations.values():
        for key in ("sapphirelogic.delay.single", "sapphirelogic.delay.ticks", "config.jade.plugin_sapphirelogic.delay"):
            require(labels.get(key), "延时器缺少提示 " + key)
    recipe = read_json(archive, DATA + "recipe" + suffix + "/sapphire_delay.json")
    require(recipe["pattern"] == [" A ", "CWC", "SSS"] and recipe["result"]["count"] == 1, "延时器用量错误")
    materials = {
        "A": "minecraft:amethyst_shard", "C": "sapphirelogic:sapphire_contact",
        "W": "sapphirelogic:copper_wire", "S": "minecraft:stone"
    }
    for symbol, expected in materials.items():
        require(item_name(recipe["key"][symbol]) == expected, "延时器材料不符 " + symbol)
    check_delay_models(archive, files)


def check_delay_models(archive, files):
    """每个方向应有一套亮灭模型和一套数字窗，数字和触点不能用不同的朝向"""
    for texture in ("block/sapphire_delay", "block/sapphire_delay_marks", "item/sapphire_delay"):
        require(ASSETS + "textures/" + texture + ".png" in files, "延时器缺图 " + texture)
    states = read_json(archive, ASSETS + "blockstates/sapphire_delay.json")
    seen = set()
    for part in states["multipart"]:
        when = part["when"]
        model = part["apply"]["model"].split(":")[1]
        face = when["facing"]
        require(part["apply"]["y"] == DIRECTIONS.index(face) * 90, "延时器模型方向错误 " + model)
        require(ASSETS + "models/" + model + ".json" in files, "缺少延时器模型 " + model)
        expected = "block/sapphire_delay"
        if "delay" in when:
            expected = expected + "/mark_" + when["delay"]
        elif when["powered"] == "true":
            expected = expected + "_on"
        require(model == expected and (face, model) not in seen, "延时器模型重复或不符 " + model)
        seen.add((face, model))
    for face in DIRECTIONS:
        require((face, "block/sapphire_delay") in seen, "缺少熄灭状态 " + face)
        require((face, "block/sapphire_delay_on") in seen, "缺少亮起状态 " + face)
        for delay in DELAY_RANGE:
            name = "block/sapphire_delay/mark_" + str(delay)
            require((face, name) in seen, "缺少延时档位 " + face + " " + name)


def check_posts(archive, translations):
    """从每个安装包确认四位数字与接头外观，拒绝混入旧模块"""
    names = set(archive.namelist())
    forbidden = ("redstone_jack", "sapphire_jack", "/tools/port/Cable", "/tools/port/Socket", "/tools/port/PortView")
    for filename in names:
        for fragment in forbidden:
            require(fragment not in filename, "安装包还在使用旧接线资源 " + filename)
    for name in ("PostLine", "PostMode", "PostRoute", "PostControls", "PostPlatform"):
        require("dev/sapphirelogic/tools/wire/" + name + ".class" in names, "接线柱缺少 " + name)
    for mode in ("bus", "blue_in", "blue_out", "red_in", "red_out", "middle"):
        for labels in translations.values():
            require(labels.get("sapphirelogic.post." + mode), "接头缺少提示 " + mode)
    for labels in translations.values():
        for key in labels:
            require(not key.startswith("sapphirelogic.port."), "出现旧接线提示 " + key)
    states = read_json(archive, ASSETS + "blockstates/signal_post.json")
    digits = {1: 0, 2: 0, 4: 0, 8: 0}
    for layer in states["multipart"]:
        name = layer["apply"]["model"].split(":")[1]
        require(ASSETS + "models/" + name + ".json" in names, "缺少接线柱外观 " + name)
        condition = layer.get("when", {})
        if "power" not in condition:
            continue
        weight = int(name.rsplit("_", 1)[-1])
        powers = condition["power"].split("|")
        for signal in range(16):
            expected = signal & weight != 0
            require((str(signal) in powers) == expected, "位权亮灭与读数不符 " + name)
        digits[weight] = digits[weight] + 1
    require(set(digits.values()) == {6}, "接线柱部分朝向没有数字")
    for label in ("signal_post", "signal_post_lit"):
        require(ASSETS + "textures/block/" + label + ".png" in names, "接线柱表面缺图 " + label)
