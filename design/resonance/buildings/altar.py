"""在村庄模板中放回程祭坛，旧村只在完整的空位上补建"""
from buildings import old_altar
from buildings.sanctum import CORE, village_altar
from pipeline.arrival import function
from pipeline.manifest import NAMESPACE

CENTER = (-20, 66, 11)
STORAGE = "sapphirelogic:echo_vale"
TEMPLATE = "sapphirelogic:resonance/return_altar"
SOIL = ("grass_block", "gravel", "dirt", "coarse_dirt", "rooted_dirt", "dirt_path")
MEADOW = ("short_grass", "allium", "oxeye_daisy", "pink_tulip", "flowering_azalea",
          "fern", "azure_bluet", "cornflower", "dandelion", "poppy")


def place(pack, site):
    """新村下沉一格，先清出上下通道，再接回石桥小路"""
    pattern = village_altar()
    pack.files["data/sapphirelogic/structure/resonance/return_altar.nbt"] = pattern.encode()
    x, y, z = CENTER
    checks = []
    old_checks = []
    for offset, block in pattern.blocks.items():
        east, height, south = offset
        point = (x + east, y + height, z + south)
        previous = site.blocks.get(point, "air")
        if previous != "air" and previous not in MEADOW and previous not in SOIL:
            raise ValueError("祭坛与村庄已有建筑重叠 " + str(point) + " " + previous)
        safe = protect(point, previous, height)
        checks.append(safe)
        old_checks.append(old_altar.guard(offset, point, safe))
        site.put(point[0], point[1], point[2], block)
    # 只清理新村小径上的花草，不替换旧村已有的道路
    for step in range(3, 6):
        point = (x + step, y + 2, z)
        if site.blocks.get(point, "air") in MEADOW:
            site.put(x + step, y + 2, z, "air")
        site.put(x + step, y + 1, z, "gravel")
    install(pack, pattern, checks, old_checks)


def protect(point, previous, height):
    """允许替换旧模板里原有的地表材料和野花，箱子或建筑会中止整次补建"""
    x, y, z = point
    here = f"{x} {y} {z}"
    condition = "execute unless block " + here + " minecraft:air"
    if height <= 1:
        condition = condition + " unless block " + here + " #" + NAMESPACE + ":altar_soil"
    elif previous in MEADOW:
        condition = condition + " unless block " + here + " minecraft:" + previous
    return condition + " run return fail"


def install(pack, pattern, checks, old_checks):
    """已有祭坛或玩家改建过的区域保留原貌，未建祭坛的旧村只检查一次"""
    x, y, z = CENTER
    low = pattern.bounds()[0]
    place_template = f"place template {TEMPLATE} {x + low[0]} {y + low[1]} {z + low[2]}"
    commands = [
        "execute unless dimension sapphirelogic:resonance run return fail",
        "execute unless data storage " + STORAGE + " ready run return fail",
        "execute if data storage " + STORAGE + " sanctum_checked run return fail",
        "data modify storage " + STORAGE + " sanctum_checked set value 1b",
        f"execute if block {x} {y} {z} {CORE} run return fail",
        f"execute if block {x} {y + 2} {z} minecraft:amethyst_block run return run function sapphirelogic:resonance/echo_vale/old_altar"
    ]
    commands.extend(checks)
    commands.append(place_template)
    legacy = ["execute unless dimension sapphirelogic:resonance run return fail",
              "execute unless data storage " + STORAGE + " altar_checked run return fail"]
    legacy.extend(old_checks)
    legacy.append(place_template)
    function(pack, "echo_vale/old_altar", legacy)
    function(pack, "echo_vale/altar", commands)


def register(pack):
    """凡是切制铜块的氧化和涂蜡状态都能作为祭坛四角，整合包也能扩展标签"""
    soil = []
    for material in SOIL:
        soil.append("minecraft:" + material)
    pack.write_json(f"data/{NAMESPACE}/tags/block/altar_soil.json", {"replace": False, "values": soil})
    corners = []
    for coating in ("", "waxed_"):
        for age in ("", "exposed_", "weathered_", "oxidized_"):
            corners.append("minecraft:" + coating + age + "cut_copper")
    path = f"data/{NAMESPACE}/tags/block/altar_corners.json"
    pack.write_json(path, {"replace": False, "values": corners})
    messages = {
        "center": ("在中央嵌入共鸣门芯", "Fit a resonance core in the center"),
        "edge": ("四边各放一块磨制深板岩", "Place polished deepslate on all four sides"),
        "clock": ("在一侧的磨制深板岩上放一台紫晶振荡器", "Place one oscillator on a deepslate edge"),
        "corner": ("四角各放一块切制铜块", "Place cut copper in all four corners"),
        "torch": ("在四个铜角上各插一支蓝晶火把", "Place a sapphire torch on each copper corner"),
        "unlit": ("让四支蓝晶火把都亮起", "Light all four sapphire torches"),
        "stand": ("站上共鸣门芯", "Stand on the resonance core"),
        "progress": ("共鸣蓄能  %s / %s", "Resonance  %s / %s"),
        "loading": ("正在寻找落脚点", "Finding a safe landing"),
        "valley": ("谐振界 · 回声谷", "The Resonance · Echo Vale"),
        "home": ("已返回主世界", "Back in the Overworld"),
        "spawn": ("已返回重生点", "Returned to spawn"),
        "missing": ("目的地不可用", "Destination unavailable"),
        "cancelled": ("共鸣中断", "Resonance interrupted"),
        "obstructed": ("附近没有安全的落脚点", "No safe landing nearby")
    }
    pack.addon.main.append("dev.sapphirelogic.resonance.content.travel.AmethystPassage")
    pack.addon.client.append("dev.sapphirelogic.resonance.tools.travel.AltarView::register")
    for name, text in messages.items():
        pack.addon.text(NAMESPACE + ".travel." + name, text[0], text[1])
