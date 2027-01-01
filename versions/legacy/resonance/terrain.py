"""将谐振界的地形表达式、群系和刷怪表转换成各代游戏能读的格式"""

NOISE_FIELDS = ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava",
                "vein_gap", "vein_ridged", "vein_toggle")
ABSENT = {"minecraft:nautilus", "minecraft:zombie_horse", "minecraft:camel_husk",
          "minecraft:parched", "minecraft:zombie_nautilus", "minecraft:happy_ghast"}


def combine(operation, first, second):
    """旧版加法、乘法和极值运算的两个输入使用固定名称"""
    return {"type": "minecraft:" + operation, "argument1": first, "argument2": second}


def density(node):
    """递归保留谷地高度和河流的计算过程，新版专用运算由等价旧运算组成"""
    if not isinstance(node, dict):
        return node
    kind = node["type"].removeprefix("minecraft:")
    if kind == "cache":
        return {"type": "minecraft:cache_2d", "argument": density(node["input"])}
    if kind == "slice":
        return {"type": "sapphirelogic_resonance:radius"}
    if kind == "gradient":
        if node["axis"] == "x":
            return {"type": "sapphirelogic_resonance:east"}
        if node["axis"] == "z":
            return {"type": "sapphirelogic_resonance:south"}
        return {"type": "minecraft:y_clamped_gradient", "from_y": node["from_coordinate"],
                "to_y": node["to_coordinate"], "from_value": node["from_value"], "to_value": node["to_value"]}
    if kind == "floor":
        return {"type": "sapphirelogic_resonance:terrace", "input": density(node["input"]), "multiple": node["multiple"]}
    if kind == "abs":
        return {"type": "minecraft:abs", "argument": density(node["input"])}
    if kind == "clamp":
        return {"type": "minecraft:clamp", "input": density(node["input"]), "min": node["min"], "max": node["max"]}
    if kind == "sub":
        return combine("add", density(node["left"]), combine("mul", density(node["right"]), -1))
    if kind == "lerp":
        # 两端各取一部分，权重加起来始终等于一
        amount = density(node["alpha"])
        rest = combine("add", 1, combine("mul", amount, -1))
        first = combine("mul", density(node["first"]), rest)
        second = combine("mul", density(node["second"]), amount)
        return combine("add", first, second)
    if kind in ("add", "mul", "max", "min"):
        return combine(kind, density(node["left"]), density(node["right"]))
    if kind in ("beardifier", "noise"):
        return node
    raise ValueError("没有对应的旧版密度函数 " + kind)


def surface(node):
    """把新版引用的床岩、表土和岩层规则展开到噪声设置里"""
    if isinstance(node, list):
        result = []
        for rule in node:
            result.append(surface(rule))
        return result
    if isinstance(node, dict):
        result = {}
        for key, value in node.items():
            if key == "result_state" and isinstance(value, str):
                result[key] = {"Name": value}
            elif key == "biome_is" and isinstance(value, str):
                result[key] = [value]
            else:
                result[key] = surface(value)
        return result
    if node in ("minecraft:on_floor", "minecraft:under_floor"):
        return {"type": "minecraft:stone_depth", "surface_type": "floor", "offset": 0,
                "secondary_depth_range": 0, "add_surface_depth": node == "minecraft:under_floor"}
    if node == "minecraft:bedrock_floor":
        edge = {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
                "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}
        return {"type": "minecraft:condition", "if_true": edge,
                "then_run": {"type": "minecraft:block", "result_state": {"Name": "minecraft:bedrock"}}}
    if node == "minecraft:overworld/underground":
        edge = {"type": "minecraft:vertical_gradient", "random_name": "minecraft:deepslate",
                "true_at_and_below": {"absolute": 0}, "false_at_and_above": {"absolute": 8}}
        return {"type": "minecraft:condition", "if_true": edge,
                "then_run": {"type": "minecraft:block", "result_state": {"Name": "minecraft:deepslate"}}}
    return node


def settings(original, rules):
    """补齐旧版噪声路由的入口，空洞和矿脉仍由谐振界自己的规则决定"""
    result = dict(original)
    result.pop("material_rule")
    result["surface_rule"] = surface(rules)
    result["noise"] = dict(original["noise"])
    result["noise"].update({"size_horizontal": 1, "size_vertical": 2})
    result["default_block"] = {"Name": "minecraft:stone"}
    result["default_fluid"] = {"Name": "minecraft:water", "Properties": {"level": "0"}}
    result["aquifers_enabled"] = False
    result["ore_veins_enabled"] = False
    router = {}
    for key, entry in original["noise_router"].items():
        if key != "chunk_surface_level":
            router[key] = density(entry)
    # 旧版按 4×4×8 单元插值，先算未截断的高度差，再限幅，避免垂直方向抹平地表
    surface_height = "sapphirelogic:vale/surface"
    column = {"type": "minecraft:y_clamped_gradient", "from_y": -64, "to_y": 320, "from_value": 64, "to_value": -320}
    depth = combine("add", surface_height, column)
    router["initial_density_without_jaggedness"] = depth
    smoothed = {"type": "minecraft:interpolated", "argument": depth}
    soil = {"type": "minecraft:clamp", "min": -1, "max": 1, "input": combine("mul", smoothed, 0.23)}
    router["final_density"] = combine("add", soil, {"type": "minecraft:beardifier"})
    for key in NOISE_FIELDS:
        router[key] = 0
    result["noise_router"] = router
    return result


def caves_settings(original, rules):
    """旧版要求提供地形采样和上下边界，新版谐振界在自己的密度表达式里已完成这两步"""
    result = settings(original, rules)
    result.pop("spawn_target", None)
    noise = result["noise"]
    noise["sampling"] = {"xz_scale": 1.0, "y_scale": 1.0, "xz_factor": 80.0, "y_factor": 160.0}
    noise["top_slide"] = {"target": 0, "size": 0, "offset": 0}
    noise["bottom_slide"] = {"target": 0, "size": 0, "offset": 0}
    noise["terrain_shaper"] = {"offset": 0, "factor": 1, "jaggedness": 0}
    return result


def dimension(original, target):
    """让床、天气、日夜和天空使用该版本原生的主世界机制"""
    result = dict(original)
    for key in ("attributes", "timelines", "default_clock", "has_ender_dragon_fight"):
        result.pop(key, None)
    result.update({"effects": "minecraft:overworld", "natural": True, "piglin_safe": False,
                   "has_raids": True, "bed_works": True, "respawn_anchor_works": False, "ultrawarm": False})
    if target.java17:
        result["monster_spawn_light_level"] = {"type": "minecraft:uniform", "value": {"min_inclusive": 0, "max_inclusive": 7}}
    if target.caves:
        result["shrunk"] = False
        result["has_stronghold"] = False
    return result


def color(value):
    """将颜色字符串转为旧版使用的整数 RGB"""
    if isinstance(value, str):
        return int(value.lstrip("#"), 16)
    return value


def biome(original, target):
    """将实际群系的水色、树叶色和各类生物的分组数量交给旧版生成器"""
    result = dict(original)
    attributes = result.pop("attributes")
    effects = {"fog_color": 0xC0D8FF, "sky_color": color(attributes.get("minecraft:visual/sky_color", "#78a7ff")),
               "water_fog_color": color(attributes.get("minecraft:visual/water_fog_color", "#249ebb"))}
    for key, value in original["effects"].items():
        effects[key] = color(value)
    result["effects"] = effects
    spawns = attributes.get("minecraft:gameplay/natural_mob_spawns", {}).get("argument", {})
    result["spawners"] = {}
    result["spawn_costs"] = spawns.get("spawn_costs", {})
    for kind, items in spawns.get("spawns_by_category", {}).items():
        group = []
        for item in items:
            entity = item["type"]
            if entity in ABSENT or target.java17 and entity in ("minecraft:bogged", "minecraft:armadillo", "minecraft:breeze"):
                continue
            if target.caves and entity in ("minecraft:frog", "minecraft:tadpole", "minecraft:allay"):
                continue
            count = item["count"]
            low = count
            high = count
            if isinstance(count, dict):
                low = count["min_inclusive"]
                high = count["max_inclusive"]
            group.append({"type": entity, "weight": item["weight"], "minCount": low, "maxCount": high})
        result["spawners"][kind] = group
    result["carvers"] = {}
    if target.early:
        result["precipitation"] = "none"
        if result.pop("has_precipitation", True):
            result["precipitation"] = "rain"
        if target.caves:
            result["category"] = "plains"
    for layer in result["features"]:
        if target.java17 and "minecraft:ore_diamond_medium" in layer:
            layer.remove("minecraft:ore_diamond_medium")
        # 基础模组会跟随原版红石矿添加蓝宝石，早期 Fabric 不会自动去重
        for suffix in ("", "_lower"):
            ore = "sapphirelogic:ore_sapphire" + suffix
            if "minecraft:ore_redstone" + suffix in layer and ore in layer:
                layer.remove(ore)
    return result
